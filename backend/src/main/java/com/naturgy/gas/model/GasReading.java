package com.naturgy.gas.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "gas_readings",
       uniqueConstraints = @UniqueConstraint(columnNames = {"cups", "fecha"}))
public class GasReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    @NotBlank
    private String cups;

    @Column(nullable = false)
    @NotNull
    private LocalDate fecha;

    @Column(nullable = false, precision = 12, scale = 3)
    @NotNull
    @DecimalMin("0.0")
    private BigDecimal lecturaM3;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @NotNull
    private Tipo tipo;

    public enum Tipo {
        REAL, ESTIMADA
    }

    public GasReading() {}

    public GasReading(String cups, LocalDate fecha, BigDecimal lecturaM3, Tipo tipo) {
        this.cups = cups;
        this.fecha = fecha;
        this.lecturaM3 = lecturaM3;
        this.tipo = tipo;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCups() { return cups; }
    public void setCups(String cups) { this.cups = cups; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public BigDecimal getLecturaM3() { return lecturaM3; }
    public void setLecturaM3(BigDecimal lecturaM3) { this.lecturaM3 = lecturaM3; }

    public Tipo getTipo() { return tipo; }
    public void setTipo(Tipo tipo) { this.tipo = tipo; }
}
