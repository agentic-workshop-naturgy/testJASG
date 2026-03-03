package com.naturgy.gas.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "billing_errors")
public class BillingError {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String cups;

    @Column(nullable = false, length = 7)
    private String period;

    @Column(nullable = false, length = 500)
    private String errorMsg;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public BillingError() {}

    public BillingError(String cups, String period, String errorMsg) {
        this.cups = cups;
        this.period = period;
        this.errorMsg = errorMsg;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCups() { return cups; }
    public void setCups(String cups) { this.cups = cups; }

    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }

    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
