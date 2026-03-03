package com.naturgy.gas.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "taxes")
public class Tax {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    @NotBlank
    private String taxCode;

    @Column(nullable = false, precision = 5, scale = 4)
    @NotNull
    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private BigDecimal taxRate;

    @Column(nullable = false)
    @NotNull
    private LocalDate vigenciaDesde;

    public Tax() {}

    public Tax(String taxCode, BigDecimal taxRate, LocalDate vigenciaDesde) {
        this.taxCode = taxCode;
        this.taxRate = taxRate;
        this.vigenciaDesde = vigenciaDesde;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTaxCode() { return taxCode; }
    public void setTaxCode(String taxCode) { this.taxCode = taxCode; }

    public BigDecimal getTaxRate() { return taxRate; }
    public void setTaxRate(BigDecimal taxRate) { this.taxRate = taxRate; }

    public LocalDate getVigenciaDesde() { return vigenciaDesde; }
    public void setVigenciaDesde(LocalDate vigenciaDesde) { this.vigenciaDesde = vigenciaDesde; }
}
