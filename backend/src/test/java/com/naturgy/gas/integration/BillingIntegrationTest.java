package com.naturgy.gas.integration;

import com.naturgy.gas.model.*;
import com.naturgy.gas.repository.*;
import com.naturgy.gas.service.BillingService;
import com.naturgy.gas.service.PdfService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class BillingIntegrationTest {

    @Autowired SupplyPointRepository supplyPointRepo;
    @Autowired GasReadingRepository gasReadingRepo;
    @Autowired GasTariffRepository gasTariffRepo;
    @Autowired GasConversionFactorRepository conversionFactorRepo;
    @Autowired TaxRepository taxRepo;
    @Autowired InvoiceRepository invoiceRepo;
    @Autowired BillingService billingService;
    @Autowired PdfService pdfService;

    @BeforeEach
    void cleanUp() {
        invoiceRepo.deleteAll();
        gasReadingRepo.deleteAll();
        supplyPointRepo.deleteAll();
        gasTariffRepo.deleteAll();
        conversionFactorRepo.deleteAll();
        taxRepo.deleteAll();
    }

    void seedData() {
        // Supply points
        supplyPointRepo.save(new SupplyPoint("ES0021000000001AA", "ZONA1", "RL1", SupplyPoint.Estado.ACTIVO));
        supplyPointRepo.save(new SupplyPoint("ES0021000000002BB", "ZONA1", "RL2", SupplyPoint.Estado.ACTIVO));
        supplyPointRepo.save(new SupplyPoint("ES0021000000003CC", "ZONA2", "RL1", SupplyPoint.Estado.ACTIVO));

        // Readings for 2026-02 billing
        gasReadingRepo.save(new GasReading("ES0021000000001AA", LocalDate.of(2026, 1, 31), new BigDecimal("1250.50"), GasReading.Tipo.REAL));
        gasReadingRepo.save(new GasReading("ES0021000000001AA", LocalDate.of(2026, 2, 28), new BigDecimal("1325.80"), GasReading.Tipo.REAL));

        gasReadingRepo.save(new GasReading("ES0021000000002BB", LocalDate.of(2026, 1, 31), new BigDecimal("900.00"), GasReading.Tipo.REAL));
        gasReadingRepo.save(new GasReading("ES0021000000002BB", LocalDate.of(2026, 2, 28), new BigDecimal("980.20"), GasReading.Tipo.ESTIMADA));

        gasReadingRepo.save(new GasReading("ES0021000000003CC", LocalDate.of(2026, 1, 31), new BigDecimal("500.00"), GasReading.Tipo.REAL));
        gasReadingRepo.save(new GasReading("ES0021000000003CC", LocalDate.of(2026, 2, 28), new BigDecimal("550.00"), GasReading.Tipo.REAL));

        // Tariffs
        gasTariffRepo.save(new GasTariff("RL1", new BigDecimal("3.85"), new BigDecimal("0.0045"), LocalDate.of(2026, 1, 1)));
        gasTariffRepo.save(new GasTariff("RL2", new BigDecimal("6.50"), new BigDecimal("0.0038"), LocalDate.of(2026, 1, 1)));

        // Conversion factors
        conversionFactorRepo.save(new GasConversionFactor("ZONA1", "2026-02", new BigDecimal("1.02"), new BigDecimal("11.68")));
        conversionFactorRepo.save(new GasConversionFactor("ZONA2", "2026-02", new BigDecimal("1.01"), new BigDecimal("11.55")));

        // Taxes
        taxRepo.save(new Tax("IVA", new BigDecimal("0.21"), LocalDate.of(2026, 1, 1)));
    }

    @Test
    @Transactional
    void testSeedBillingInvoicesPdf() throws Exception {
        seedData();

        // Run billing for 2026-02
        BillingService.BillingResult result = billingService.runBilling("2026-02");

        assertThat(result.getPeriod()).isEqualTo("2026-02");
        assertThat(result.getInvoiced()).isEqualTo(3);
        assertThat(result.getErrors()).isEqualTo(0);

        // Verify invoices
        List<Invoice> invoices = invoiceRepo.findAll();
        assertThat(invoices).hasSize(3);

        for (Invoice inv : invoices) {
            assertThat(inv.getNumeroFactura()).startsWith("GAS-202602-");
            assertThat(inv.getBase()).isGreaterThan(BigDecimal.ZERO);
            assertThat(inv.getImpuestos()).isGreaterThan(BigDecimal.ZERO);
            assertThat(inv.getTotal()).isGreaterThan(BigDecimal.ZERO);
            assertThat(inv.getLines()).hasSizeGreaterThanOrEqualTo(3); // fijo, variable, IVA
            assertThat(inv.getBase().scale()).isEqualTo(2);
            assertThat(inv.getImpuestos().scale()).isEqualTo(2);
            assertThat(inv.getTotal().scale()).isEqualTo(2);

            // Verify total = base + impuestos
            assertThat(inv.getTotal()).isEqualByComparingTo(inv.getBase().add(inv.getImpuestos()));

            // Verify PDF generation
            byte[] pdf = pdfService.generateInvoicePdf(inv);
            assertThat(pdf).isNotEmpty();
            // PDF starts with %PDF magic bytes
            assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");
        }
    }

    @Test
    void testIdempotency() {
        seedData();

        // Run billing twice
        BillingService.BillingResult result1 = billingService.runBilling("2026-02");
        BillingService.BillingResult result2 = billingService.runBilling("2026-02");

        // Should still have exactly 3 invoices (idempotent)
        List<Invoice> invoices = invoiceRepo.findAll();
        assertThat(invoices).hasSize(3);
        assertThat(result1.getInvoiced()).isEqualTo(3);
        assertThat(result2.getInvoiced()).isEqualTo(3);
    }

    @Test
    void testCupsWithoutReadingsProducesError() {
        // Only seed supply point and masters, no readings for one CUPS
        supplyPointRepo.save(new SupplyPoint("ES0021000000099ZZ", "ZONA1", "RL1", SupplyPoint.Estado.ACTIVO));
        gasTariffRepo.save(new GasTariff("RL1", new BigDecimal("3.85"), new BigDecimal("0.0045"), LocalDate.of(2026, 1, 1)));
        conversionFactorRepo.save(new GasConversionFactor("ZONA1", "2026-02", new BigDecimal("1.02"), new BigDecimal("11.68")));
        taxRepo.save(new Tax("IVA", new BigDecimal("0.21"), LocalDate.of(2026, 1, 1)));

        BillingService.BillingResult result = billingService.runBilling("2026-02");

        assertThat(result.getErrors()).isEqualTo(1);
        assertThat(result.getInvoiced()).isEqualTo(0);
    }
}
