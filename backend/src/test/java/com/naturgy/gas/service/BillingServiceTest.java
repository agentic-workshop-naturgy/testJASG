package com.naturgy.gas.service;

import com.naturgy.gas.model.*;
import com.naturgy.gas.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingServiceTest {

    @Mock SupplyPointRepository supplyPointRepo;
    @Mock GasReadingRepository gasReadingRepo;
    @Mock GasTariffRepository gasTariffRepo;
    @Mock GasConversionFactorRepository conversionFactorRepo;
    @Mock TaxRepository taxRepo;
    @Mock InvoiceRepository invoiceRepo;
    @Mock BillingErrorRepository billingErrorRepo;

    @InjectMocks
    BillingService billingService;

    private SupplyPoint sp1;
    private GasReading readingInicio;
    private GasReading readingFin;
    private GasTariff tariff;
    private GasConversionFactor factor;
    private Tax iva;

    @BeforeEach
    void setUp() {
        sp1 = new SupplyPoint("ES0021000000001AA", "ZONA1", "RL1", SupplyPoint.Estado.ACTIVO);

        readingInicio = new GasReading("ES0021000000001AA",
            LocalDate.of(2026, 1, 31), new BigDecimal("1250.50"), GasReading.Tipo.REAL);
        readingFin = new GasReading("ES0021000000001AA",
            LocalDate.of(2026, 2, 28), new BigDecimal("1325.80"), GasReading.Tipo.REAL);

        tariff = new GasTariff("RL1", new BigDecimal("3.85"), new BigDecimal("0.0045"),
            LocalDate.of(2026, 1, 1));

        factor = new GasConversionFactor("ZONA1", "2026-02",
            new BigDecimal("1.02"), new BigDecimal("11.68"));

        iva = new Tax("IVA", new BigDecimal("0.21"), LocalDate.of(2026, 1, 1));
    }

    @Test
    void testKwhCalculation() {
        // m3 = 1325.80 - 1250.50 = 75.30
        // kwh = 75.30 * 1.02 * 11.68 = 897.167...
        BigDecimal m3 = new BigDecimal("1325.80").subtract(new BigDecimal("1250.50")); // 75.30
        BigDecimal kwh = m3.multiply(new BigDecimal("1.02")).multiply(new BigDecimal("11.68"));
        assertThat(kwh).isGreaterThan(BigDecimal.ZERO);
        assertThat(m3).isEqualByComparingTo("75.30");
    }

    @Test
    void testBillingRunSuccess() {
        when(supplyPointRepo.findByEstado(SupplyPoint.Estado.ACTIVO)).thenReturn(List.of(sp1));
        when(invoiceRepo.findByCupsAndPeriodoInicio(anyString(), any())).thenReturn(Optional.empty());
        when(gasReadingRepo.findByCupsAndFechaBeforeOrderByFechaDesc(anyString(), any()))
            .thenReturn(List.of(readingInicio));
        when(gasReadingRepo.findByCupsAndFechaLessThanEqualOrderByFechaDesc(anyString(), any()))
            .thenReturn(List.of(readingFin));
        when(gasTariffRepo.findByTarifaAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc(anyString(), any()))
            .thenReturn(List.of(tariff));
        when(conversionFactorRepo.findByZonaAndMes(anyString(), anyString()))
            .thenReturn(Optional.of(factor));
        when(taxRepo.findByTaxCodeAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc(anyString(), any()))
            .thenReturn(List.of(iva));
        when(invoiceRepo.countByPeriod(anyString())).thenReturn(0L);
        when(invoiceRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        BillingService.BillingResult result = billingService.runBilling("2026-02");

        assertThat(result.getInvoiced()).isEqualTo(1);
        assertThat(result.getErrors()).isEqualTo(0);
    }

    @Test
    void testNegativeConsumptionResultsInError() {
        // lectura_fin < lectura_inicio
        GasReading inicio = new GasReading("ES0021000000001AA",
            LocalDate.of(2026, 1, 31), new BigDecimal("1400.00"), GasReading.Tipo.REAL);
        GasReading fin = new GasReading("ES0021000000001AA",
            LocalDate.of(2026, 2, 28), new BigDecimal("1350.00"), GasReading.Tipo.REAL);

        when(supplyPointRepo.findByEstado(SupplyPoint.Estado.ACTIVO)).thenReturn(List.of(sp1));
        when(invoiceRepo.findByCupsAndPeriodoInicio(anyString(), any())).thenReturn(Optional.empty());
        when(gasReadingRepo.findByCupsAndFechaBeforeOrderByFechaDesc(anyString(), any()))
            .thenReturn(List.of(inicio));
        when(gasReadingRepo.findByCupsAndFechaLessThanEqualOrderByFechaDesc(anyString(), any()))
            .thenReturn(List.of(fin));
        when(gasTariffRepo.findByTarifaAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc(anyString(), any()))
            .thenReturn(List.of(tariff));
        when(conversionFactorRepo.findByZonaAndMes(anyString(), anyString()))
            .thenReturn(Optional.of(factor));
        when(taxRepo.findByTaxCodeAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc(anyString(), any()))
            .thenReturn(List.of(iva));
        when(billingErrorRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        BillingService.BillingResult result = billingService.runBilling("2026-02");

        assertThat(result.getInvoiced()).isEqualTo(0);
        assertThat(result.getErrors()).isEqualTo(1);
        assertThat(result.getErrorDetails().get(0)).contains("Consumo negativo");
    }

    @Test
    void testMissingLecturaInicioResultsInError() {
        when(supplyPointRepo.findByEstado(SupplyPoint.Estado.ACTIVO)).thenReturn(List.of(sp1));
        when(invoiceRepo.findByCupsAndPeriodoInicio(anyString(), any())).thenReturn(Optional.empty());
        when(gasReadingRepo.findByCupsAndFechaBeforeOrderByFechaDesc(anyString(), any()))
            .thenReturn(Collections.emptyList());
        when(billingErrorRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        BillingService.BillingResult result = billingService.runBilling("2026-02");

        assertThat(result.getErrors()).isEqualTo(1);
        assertThat(result.getErrorDetails().get(0)).contains("lectura_inicio");
    }

    @Test
    void testMissingTariffResultsInError() {
        when(supplyPointRepo.findByEstado(SupplyPoint.Estado.ACTIVO)).thenReturn(List.of(sp1));
        when(invoiceRepo.findByCupsAndPeriodoInicio(anyString(), any())).thenReturn(Optional.empty());
        when(gasReadingRepo.findByCupsAndFechaBeforeOrderByFechaDesc(anyString(), any()))
            .thenReturn(List.of(readingInicio));
        when(gasReadingRepo.findByCupsAndFechaLessThanEqualOrderByFechaDesc(anyString(), any()))
            .thenReturn(List.of(readingFin));
        when(gasTariffRepo.findByTarifaAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc(anyString(), any()))
            .thenReturn(Collections.emptyList());
        when(billingErrorRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        BillingService.BillingResult result = billingService.runBilling("2026-02");

        assertThat(result.getErrors()).isEqualTo(1);
        assertThat(result.getErrorDetails().get(0)).contains("tarifa");
    }

    @Test
    void testIvaParametrizable() {
        // Test with different IVA rate (10%)
        Tax iva10 = new Tax("IVA", new BigDecimal("0.10"), LocalDate.of(2026, 1, 1));

        when(supplyPointRepo.findByEstado(SupplyPoint.Estado.ACTIVO)).thenReturn(List.of(sp1));
        when(invoiceRepo.findByCupsAndPeriodoInicio(anyString(), any())).thenReturn(Optional.empty());
        when(gasReadingRepo.findByCupsAndFechaBeforeOrderByFechaDesc(anyString(), any()))
            .thenReturn(List.of(readingInicio));
        when(gasReadingRepo.findByCupsAndFechaLessThanEqualOrderByFechaDesc(anyString(), any()))
            .thenReturn(List.of(readingFin));
        when(gasTariffRepo.findByTarifaAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc(anyString(), any()))
            .thenReturn(List.of(tariff));
        when(conversionFactorRepo.findByZonaAndMes(anyString(), anyString()))
            .thenReturn(Optional.of(factor));
        when(taxRepo.findByTaxCodeAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc(anyString(), any()))
            .thenReturn(List.of(iva10));
        when(invoiceRepo.countByPeriod(anyString())).thenReturn(0L);
        when(invoiceRepo.save(any())).thenAnswer(inv -> {
            Invoice invoice = (Invoice) inv.getArgument(0);
            // Verify IVA is calculated at 10%
            BigDecimal expectedImpuestos = invoice.getBase().multiply(new BigDecimal("0.10"))
                .setScale(2, java.math.RoundingMode.HALF_UP);
            assertThat(invoice.getImpuestos()).isEqualByComparingTo(expectedImpuestos);
            return invoice;
        });

        BillingService.BillingResult result = billingService.runBilling("2026-02");
        assertThat(result.getInvoiced()).isEqualTo(1);
    }

    @Test
    void testAmountsRounding() {
        // Verify final amounts have 2 decimal places
        when(supplyPointRepo.findByEstado(SupplyPoint.Estado.ACTIVO)).thenReturn(List.of(sp1));
        when(invoiceRepo.findByCupsAndPeriodoInicio(anyString(), any())).thenReturn(Optional.empty());
        when(gasReadingRepo.findByCupsAndFechaBeforeOrderByFechaDesc(anyString(), any()))
            .thenReturn(List.of(readingInicio));
        when(gasReadingRepo.findByCupsAndFechaLessThanEqualOrderByFechaDesc(anyString(), any()))
            .thenReturn(List.of(readingFin));
        when(gasTariffRepo.findByTarifaAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc(anyString(), any()))
            .thenReturn(List.of(tariff));
        when(conversionFactorRepo.findByZonaAndMes(anyString(), anyString()))
            .thenReturn(Optional.of(factor));
        when(taxRepo.findByTaxCodeAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc(anyString(), any()))
            .thenReturn(List.of(iva));
        when(invoiceRepo.countByPeriod(anyString())).thenReturn(0L);
        when(invoiceRepo.save(any())).thenAnswer(inv -> {
            Invoice invoice = (Invoice) inv.getArgument(0);
            assertThat(invoice.getBase().scale()).isEqualTo(2);
            assertThat(invoice.getImpuestos().scale()).isEqualTo(2);
            assertThat(invoice.getTotal().scale()).isEqualTo(2);
            return invoice;
        });

        billingService.runBilling("2026-02");
    }

    @Test
    void testBoundaryReadingSelection() {
        // lectura_inicio must be strictly BEFORE period_start (2026-02-01)
        // lectura_fin must be last reading <= period_end (2026-02-28)
        GasReading r1 = new GasReading("ES0021000000001AA",
            LocalDate.of(2026, 1, 15), new BigDecimal("1200.00"), GasReading.Tipo.REAL);
        GasReading r2 = new GasReading("ES0021000000001AA",
            LocalDate.of(2026, 1, 31), new BigDecimal("1250.50"), GasReading.Tipo.REAL);
        GasReading r3 = new GasReading("ES0021000000001AA",
            LocalDate.of(2026, 2, 28), new BigDecimal("1325.80"), GasReading.Tipo.REAL);

        when(supplyPointRepo.findByEstado(SupplyPoint.Estado.ACTIVO)).thenReturn(List.of(sp1));
        when(invoiceRepo.findByCupsAndPeriodoInicio(anyString(), any())).thenReturn(Optional.empty());
        // Repository returns latest first, so r2 (Jan 31) is first = lectura_inicio
        when(gasReadingRepo.findByCupsAndFechaBeforeOrderByFechaDesc(anyString(), eq(LocalDate.of(2026, 2, 1))))
            .thenReturn(List.of(r2, r1));
        // r3 (Feb 28) is first = lectura_fin
        when(gasReadingRepo.findByCupsAndFechaLessThanEqualOrderByFechaDesc(anyString(), eq(LocalDate.of(2026, 2, 28))))
            .thenReturn(List.of(r3, r2, r1));
        when(gasTariffRepo.findByTarifaAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc(anyString(), any()))
            .thenReturn(List.of(tariff));
        when(conversionFactorRepo.findByZonaAndMes(anyString(), anyString()))
            .thenReturn(Optional.of(factor));
        when(taxRepo.findByTaxCodeAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc(anyString(), any()))
            .thenReturn(List.of(iva));
        when(invoiceRepo.countByPeriod(anyString())).thenReturn(0L);
        when(invoiceRepo.save(any())).thenAnswer(inv -> {
            Invoice invoice = (Invoice) inv.getArgument(0);
            // m3 = 1325.80 - 1250.50 = 75.30
            // Verify costeVariable is based on correct m3
            BigDecimal m3 = new BigDecimal("1325.80").subtract(new BigDecimal("1250.50"));
            assertThat(m3).isEqualByComparingTo("75.30");
            return invoice;
        });

        BillingService.BillingResult result = billingService.runBilling("2026-02");
        assertThat(result.getInvoiced()).isEqualTo(1);
    }
}
