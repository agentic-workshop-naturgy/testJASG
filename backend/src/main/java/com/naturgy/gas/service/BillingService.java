package com.naturgy.gas.service;

import com.naturgy.gas.model.*;
import com.naturgy.gas.repository.*;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class BillingService {

    private static final Logger log = LoggerFactory.getLogger(BillingService.class);
    private static final BigDecimal ALQUILER_DEFAULT = BigDecimal.ZERO;

    private final SupplyPointRepository supplyPointRepo;
    private final GasReadingRepository gasReadingRepo;
    private final GasTariffRepository gasTariffRepo;
    private final GasConversionFactorRepository conversionFactorRepo;
    private final TaxRepository taxRepo;
    private final InvoiceRepository invoiceRepo;
    private final BillingErrorRepository billingErrorRepo;

    public BillingService(SupplyPointRepository supplyPointRepo,
                          GasReadingRepository gasReadingRepo,
                          GasTariffRepository gasTariffRepo,
                          GasConversionFactorRepository conversionFactorRepo,
                          TaxRepository taxRepo,
                          InvoiceRepository invoiceRepo,
                          BillingErrorRepository billingErrorRepo) {
        this.supplyPointRepo = supplyPointRepo;
        this.gasReadingRepo = gasReadingRepo;
        this.gasTariffRepo = gasTariffRepo;
        this.conversionFactorRepo = conversionFactorRepo;
        this.taxRepo = taxRepo;
        this.invoiceRepo = invoiceRepo;
        this.billingErrorRepo = billingErrorRepo;
    }

    @Transactional
    public BillingResult runBilling(String period) {
        YearMonth ym = YearMonth.parse(period);
        LocalDate periodStart = ym.atDay(1);
        LocalDate periodEnd = ym.atEndOfMonth();
        String yyyymm = ym.toString().replace("-", "");

        List<SupplyPoint> activeCups = supplyPointRepo.findByEstado(SupplyPoint.Estado.ACTIVO);

        int invoiced = 0;
        int errors = 0;
        List<String> errorDetails = new ArrayList<>();

        for (SupplyPoint sp : activeCups) {
            String cups = sp.getCups();

            // Idempotency: clear previous billing run for this (cups, period)
            Optional<Invoice> existing = invoiceRepo.findByCupsAndPeriodoInicio(cups, periodStart);
            existing.ifPresent(inv -> invoiceRepo.delete(inv));
            billingErrorRepo.deleteByCupsAndPeriod(cups, period);

            try {
                Invoice inv = computeInvoice(sp, period, ym, periodStart, periodEnd, yyyymm);
                invoiceRepo.save(inv);
                invoiced++;
                log.info("Invoiced CUPS {} period {}: total={}", cups, period, inv.getTotal());
            } catch (BillingException be) {
                BillingError billingError = new BillingError(cups, period, be.getMessage());
                billingErrorRepo.save(billingError);
                errors++;
                errorDetails.add(cups + ": " + be.getMessage());
                log.warn("Billing error for CUPS {} period {}: {}", cups, period, be.getMessage());
            }
        }

        return new BillingResult(period, invoiced, errors, errorDetails);
    }

    private Invoice computeInvoice(SupplyPoint sp, String period, YearMonth ym,
                                   LocalDate periodStart, LocalDate periodEnd, String yyyymm) {
        String cups = sp.getCups();

        // 1) Boundary readings
        List<GasReading> beforeReadings = gasReadingRepo.findByCupsAndFechaBeforeOrderByFechaDesc(cups, periodStart);
        if (beforeReadings.isEmpty()) {
            throw new BillingException("No se encontró lectura_inicio (fecha < " + periodStart + ")");
        }
        GasReading lecturaInicio = beforeReadings.get(0);

        List<GasReading> endReadings = gasReadingRepo.findByCupsAndFechaLessThanEqualOrderByFechaDesc(cups, periodEnd);
        if (endReadings.isEmpty()) {
            throw new BillingException("No se encontró lectura_fin (fecha <= " + periodEnd + ")");
        }
        GasReading lecturaFin = endReadings.get(0);

        // 2) Tariff
        String tarifaCod = sp.getTarifa();
        List<GasTariff> tariffs = gasTariffRepo.findByTarifaAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc(tarifaCod, periodEnd);
        if (tariffs.isEmpty()) {
            throw new BillingException("No se encontró tarifa " + tarifaCod + " vigente en " + periodEnd);
        }
        GasTariff tariff = tariffs.get(0);

        // 3) Conversion factors
        String zona = sp.getZona();
        Optional<GasConversionFactor> factorOpt = conversionFactorRepo.findByZonaAndMes(zona, period);
        if (factorOpt.isEmpty()) {
            throw new BillingException("No se encontró factor de conversión para zona=" + zona + " mes=" + period);
        }
        GasConversionFactor factor = factorOpt.get();

        // 4) Taxes (IVA)
        List<Tax> taxes = taxRepo.findByTaxCodeAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc("IVA", periodEnd);
        if (taxes.isEmpty()) {
            throw new BillingException("No se encontró IVA vigente en " + periodEnd);
        }
        Tax iva = taxes.get(0);

        // Calculations
        BigDecimal m3Consumidos = lecturaFin.getLecturaM3().subtract(lecturaInicio.getLecturaM3());
        if (m3Consumidos.compareTo(BigDecimal.ZERO) < 0) {
            throw new BillingException("Consumo negativo: lectura_fin=" + lecturaFin.getLecturaM3()
                + " < lectura_inicio=" + lecturaInicio.getLecturaM3());
        }

        // kWh = m3 * coef_conv * pcs_kwh_m3 (scale=3)
        BigDecimal kwh = m3Consumidos
            .multiply(factor.getCoefConv())
            .multiply(factor.getPcsKwhM3())
            .setScale(3, RoundingMode.HALF_UP);

        // Fixed term (prorate: for monthly billing days_in_period == days_in_month)
        int daysInMonth = ym.lengthOfMonth();
        BigDecimal costeFijo = tariff.getFijoMesEur()
            .multiply(BigDecimal.valueOf(daysInMonth))
            .divide(BigDecimal.valueOf(daysInMonth), 2, RoundingMode.HALF_UP);

        // Variable term
        BigDecimal costeVariable = kwh.multiply(tariff.getVariableEurKwh())
            .setScale(2, RoundingMode.HALF_UP);

        // Alquiler (optional, default 0)
        BigDecimal alquiler = ALQUILER_DEFAULT.setScale(2, RoundingMode.HALF_UP);

        // Base imponible
        BigDecimal base = costeFijo.add(costeVariable).add(alquiler)
            .setScale(2, RoundingMode.HALF_UP);

        // IVA
        BigDecimal impuestos = base.multiply(iva.getTaxRate())
            .setScale(2, RoundingMode.HALF_UP);

        // Total
        BigDecimal total = base.add(impuestos).setScale(2, RoundingMode.HALF_UP);

        // Invoice number: GAS-{YYYYMM}-{CUPS}-{seq}
        long seq = invoiceRepo.countByPeriod(period) + 1;
        String numeroFactura = String.format("GAS-%s-%s-%03d", yyyymm, cups, seq);

        Invoice invoice = new Invoice();
        invoice.setNumeroFactura(numeroFactura);
        invoice.setCups(cups);
        invoice.setPeriodoInicio(periodStart);
        invoice.setPeriodoFin(periodEnd);
        invoice.setBase(base);
        invoice.setImpuestos(impuestos);
        invoice.setTotal(total);
        invoice.setFechaEmision(LocalDate.now());

        // Invoice lines
        InvoiceLine lineaFija = new InvoiceLine();
        lineaFija.setInvoice(invoice);
        lineaFija.setTipo(InvoiceLine.LineType.TERMINO_FIJO);
        lineaFija.setDescripcion("Término fijo");
        lineaFija.setCantidad(BigDecimal.ONE);
        lineaFija.setPrecioUnitario(tariff.getFijoMesEur().setScale(6, RoundingMode.HALF_UP));
        lineaFija.setImporte(costeFijo);

        InvoiceLine lineaVariable = new InvoiceLine();
        lineaVariable.setInvoice(invoice);
        lineaVariable.setTipo(InvoiceLine.LineType.TERMINO_VARIABLE);
        lineaVariable.setDescripcion("Término variable");
        lineaVariable.setCantidad(kwh);
        lineaVariable.setPrecioUnitario(tariff.getVariableEurKwh().setScale(6, RoundingMode.HALF_UP));
        lineaVariable.setImporte(costeVariable);

        InvoiceLine lineaIva = new InvoiceLine();
        lineaIva.setInvoice(invoice);
        lineaIva.setTipo(InvoiceLine.LineType.IVA);
        lineaIva.setDescripcion("IVA");
        lineaIva.setCantidad(iva.getTaxRate().setScale(3, RoundingMode.HALF_UP));
        lineaIva.setPrecioUnitario(base.setScale(6, RoundingMode.HALF_UP));
        lineaIva.setImporte(impuestos);

        invoice.getLines().add(lineaFija);
        invoice.getLines().add(lineaVariable);

        if (alquiler.compareTo(BigDecimal.ZERO) > 0) {
            InvoiceLine lineaAlquiler = new InvoiceLine();
            lineaAlquiler.setInvoice(invoice);
            lineaAlquiler.setTipo(InvoiceLine.LineType.ALQUILER);
            lineaAlquiler.setDescripcion("Alquiler contador");
            lineaAlquiler.setCantidad(BigDecimal.ONE);
            lineaAlquiler.setPrecioUnitario(alquiler.setScale(6, RoundingMode.HALF_UP));
            lineaAlquiler.setImporte(alquiler);
            invoice.getLines().add(lineaAlquiler);
        }

        invoice.getLines().add(lineaIva);

        return invoice;
    }

    public static class BillingResult {
        private final String period;
        private final int invoiced;
        private final int errors;
        private final List<String> errorDetails;

        public BillingResult(String period, int invoiced, int errors, List<String> errorDetails) {
            this.period = period;
            this.invoiced = invoiced;
            this.errors = errors;
            this.errorDetails = errorDetails;
        }

        public String getPeriod() { return period; }
        public int getInvoiced() { return invoiced; }
        public int getErrors() { return errors; }
        public List<String> getErrorDetails() { return errorDetails; }
    }

    public static class BillingException extends RuntimeException {
        public BillingException(String message) {
            super(message);
        }
    }
}
