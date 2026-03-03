package com.naturgy.gas.repository;

import com.naturgy.gas.model.GasReading;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GasReadingRepository extends JpaRepository<GasReading, Long> {

    List<GasReading> findByCupsOrderByFechaDesc(String cups);

    @Query("SELECT r FROM GasReading r WHERE r.cups = :cups AND r.fecha < :date ORDER BY r.fecha DESC")
    List<GasReading> findByCupsAndFechaBeforeOrderByFechaDesc(
            @Param("cups") String cups, @Param("date") LocalDate date);

    @Query("SELECT r FROM GasReading r WHERE r.cups = :cups AND r.fecha <= :date ORDER BY r.fecha DESC")
    List<GasReading> findByCupsAndFechaLessThanEqualOrderByFechaDesc(
            @Param("cups") String cups, @Param("date") LocalDate date);

    boolean existsByCupsAndFecha(String cups, LocalDate fecha);
}
