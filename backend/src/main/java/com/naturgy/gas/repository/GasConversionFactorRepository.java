package com.naturgy.gas.repository;

import com.naturgy.gas.model.GasConversionFactor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface GasConversionFactorRepository extends JpaRepository<GasConversionFactor, Long> {

    Optional<GasConversionFactor> findByZonaAndMes(String zona, String mes);
}
