package com.naturgy.gas.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "supply_points")
public class SupplyPoint {

    @Id
    @Column(nullable = false, unique = true, length = 30)
    @NotBlank
    private String cups;

    @Column(nullable = false)
    @NotBlank
    private String zona;

    @Column(nullable = false)
    @NotBlank
    private String tarifa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    @NotNull
    private Estado estado;

    public enum Estado {
        ACTIVO, INACTIVO
    }

    public SupplyPoint() {}

    public SupplyPoint(String cups, String zona, String tarifa, Estado estado) {
        this.cups = cups;
        this.zona = zona;
        this.tarifa = tarifa;
        this.estado = estado;
    }

    public String getCups() { return cups; }
    public void setCups(String cups) { this.cups = cups; }

    public String getZona() { return zona; }
    public void setZona(String zona) { this.zona = zona; }

    public String getTarifa() { return tarifa; }
    public void setTarifa(String tarifa) { this.tarifa = tarifa; }

    public Estado getEstado() { return estado; }
    public void setEstado(Estado estado) { this.estado = estado; }
}
