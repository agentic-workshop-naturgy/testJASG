package com.naturgy.gas.config;

import com.naturgy.gas.model.*;
import com.naturgy.gas.repository.*;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.*;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;

@Component
public class CsvDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CsvDataLoader.class);

    private final SupplyPointRepository supplyPointRepo;
    private final GasReadingRepository gasReadingRepo;
    private final GasTariffRepository gasTariffRepo;
    private final GasConversionFactorRepository conversionFactorRepo;
    private final TaxRepository taxRepo;

    public CsvDataLoader(SupplyPointRepository supplyPointRepo,
                         GasReadingRepository gasReadingRepo,
                         GasTariffRepository gasTariffRepo,
                         GasConversionFactorRepository conversionFactorRepo,
                         TaxRepository taxRepo) {
        this.supplyPointRepo = supplyPointRepo;
        this.gasReadingRepo = gasReadingRepo;
        this.gasTariffRepo = gasTariffRepo;
        this.conversionFactorRepo = conversionFactorRepo;
        this.taxRepo = taxRepo;
    }

    @Override
    public void run(String... args) throws Exception {
        String basePath = resolveSamplesPath();
        if (basePath == null) {
            log.warn("CSV samples directory not found, skipping seed load.");
            return;
        }
        log.info("Loading CSV seed data from: {}", basePath);
        loadSupplyPoints(basePath);
        loadGasReadings(basePath);
        loadGasTariffs(basePath);
        loadConversionFactors(basePath);
        loadTaxes(basePath);
        log.info("CSV seed data loaded successfully.");
    }

    private String resolveSamplesPath() {
        // Try relative to working directory (useful when running from backend/ or project root)
        String[] candidates = {
            "_data/db/samples",
            "../_data/db/samples",
            "../../_data/db/samples"
        };
        for (String candidate : candidates) {
            Path p = Paths.get(candidate);
            if (Files.isDirectory(p)) {
                return p.toAbsolutePath().toString();
            }
        }
        // Try absolute path that works in CI
        Path abs = Paths.get("/home/runner/work/testJASG/testJASG/_data/db/samples");
        if (Files.isDirectory(abs)) {
            return abs.toString();
        }
        return null;
    }

    private List<String[]> readCsv(String basePath, String filename) throws IOException, CsvException {
        Path filePath = Paths.get(basePath, filename);
        try (CSVReader reader = new CSVReader(new FileReader(filePath.toFile()))) {
            List<String[]> rows = reader.readAll();
            if (!rows.isEmpty()) rows.remove(0); // remove header
            return rows;
        }
    }

    private void loadSupplyPoints(String basePath) {
        if (supplyPointRepo.count() > 0) {
            log.info("supply_points already populated, skipping.");
            return;
        }
        try {
            List<String[]> rows = readCsv(basePath, "supply-points.csv");
            for (String[] row : rows) {
                SupplyPoint sp = new SupplyPoint(
                    row[0].trim(),
                    row[1].trim(),
                    row[2].trim(),
                    SupplyPoint.Estado.valueOf(row[3].trim())
                );
                supplyPointRepo.save(sp);
            }
            log.info("Loaded {} supply points.", rows.size());
        } catch (Exception e) {
            log.error("Failed to load supply-points.csv: {}", e.getMessage());
        }
    }

    private void loadGasReadings(String basePath) {
        if (gasReadingRepo.count() > 0) {
            log.info("gas_readings already populated, skipping.");
            return;
        }
        try {
            List<String[]> rows = readCsv(basePath, "gas-readings.csv");
            for (String[] row : rows) {
                GasReading gr = new GasReading(
                    row[0].trim(),
                    LocalDate.parse(row[1].trim()),
                    new BigDecimal(row[2].trim()),
                    GasReading.Tipo.valueOf(row[3].trim())
                );
                gasReadingRepo.save(gr);
            }
            log.info("Loaded {} gas readings.", rows.size());
        } catch (Exception e) {
            log.error("Failed to load gas-readings.csv: {}", e.getMessage());
        }
    }

    private void loadGasTariffs(String basePath) {
        if (gasTariffRepo.count() > 0) {
            log.info("gas_tariffs already populated, skipping.");
            return;
        }
        try {
            List<String[]> rows = readCsv(basePath, "gas-tariffs.csv");
            for (String[] row : rows) {
                GasTariff gt = new GasTariff(
                    row[0].trim(),
                    new BigDecimal(row[1].trim()),
                    new BigDecimal(row[2].trim()),
                    LocalDate.parse(row[3].trim())
                );
                gasTariffRepo.save(gt);
            }
            log.info("Loaded {} gas tariffs.", rows.size());
        } catch (Exception e) {
            log.error("Failed to load gas-tariffs.csv: {}", e.getMessage());
        }
    }

    private void loadConversionFactors(String basePath) {
        if (conversionFactorRepo.count() > 0) {
            log.info("gas_conversion_factors already populated, skipping.");
            return;
        }
        try {
            List<String[]> rows = readCsv(basePath, "gas-conversion-factors.csv");
            for (String[] row : rows) {
                GasConversionFactor gcf = new GasConversionFactor(
                    row[0].trim(),
                    row[1].trim(),
                    new BigDecimal(row[2].trim()),
                    new BigDecimal(row[3].trim())
                );
                conversionFactorRepo.save(gcf);
            }
            log.info("Loaded {} conversion factors.", rows.size());
        } catch (Exception e) {
            log.error("Failed to load gas-conversion-factors.csv: {}", e.getMessage());
        }
    }

    private void loadTaxes(String basePath) {
        if (taxRepo.count() > 0) {
            log.info("taxes already populated, skipping.");
            return;
        }
        try {
            List<String[]> rows = readCsv(basePath, "taxes.csv");
            for (String[] row : rows) {
                Tax tax = new Tax(
                    row[0].trim(),
                    new BigDecimal(row[1].trim()),
                    LocalDate.parse(row[2].trim())
                );
                taxRepo.save(tax);
            }
            log.info("Loaded {} taxes.", rows.size());
        } catch (Exception e) {
            log.error("Failed to load taxes.csv: {}", e.getMessage());
        }
    }
}
