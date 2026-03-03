package com.naturgy.gas.controller;

import com.naturgy.gas.service.BillingService;
import com.naturgy.gas.service.BillingService.BillingResult;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/gas/billing")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @PostMapping("/run")
    public BillingResult runBilling(@RequestParam String period) {
        if (!period.matches("\\d{4}-\\d{2}")) {
            throw new IllegalArgumentException("Period must be in YYYY-MM format, got: " + period);
        }
        return billingService.runBilling(period);
    }
}
