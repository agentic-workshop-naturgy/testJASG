package com.naturgy.gas.repository;

import com.naturgy.gas.model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    Optional<Invoice> findByCupsAndPeriodoInicio(String cups, LocalDate periodoInicio);

    List<Invoice> findByCups(String cups);

    @Query("SELECT i FROM Invoice i WHERE (:cups IS NULL OR i.cups = :cups) " +
           "AND (:periodoInicio IS NULL OR i.periodoInicio = :periodoInicio) " +
           "AND (:fechaEmision IS NULL OR i.fechaEmision = :fechaEmision) " +
           "ORDER BY i.fechaEmision DESC")
    List<Invoice> findWithFilters(
            @Param("cups") String cups,
            @Param("periodoInicio") LocalDate periodoInicio,
            @Param("fechaEmision") LocalDate fechaEmision);

    @Query("SELECT COUNT(i) FROM Invoice i WHERE FUNCTION('FORMATDATETIME', i.periodoInicio, 'yyyy-MM') = :period")
    long countByPeriod(@Param("period") String period);
}
