package com.naturgy.gas.repository;

import com.naturgy.gas.model.Tax;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface TaxRepository extends JpaRepository<Tax, Long> {

    @Query("SELECT t FROM Tax t WHERE t.taxCode = :taxCode AND t.vigenciaDesde <= :date ORDER BY t.vigenciaDesde DESC")
    List<Tax> findByTaxCodeAndVigenciaDesdeLessThanEqualOrderByVigenciaDesdeDesc(
            @Param("taxCode") String taxCode, @Param("date") LocalDate date);
}
