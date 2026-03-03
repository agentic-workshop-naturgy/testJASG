package com.naturgy.gas.controller;

import com.naturgy.gas.exception.ResourceNotFoundException;
import com.naturgy.gas.model.Invoice;
import com.naturgy.gas.repository.InvoiceRepository;
import com.naturgy.gas.service.PdfService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/gas/invoices")
public class InvoiceController {

    private final InvoiceRepository invoiceRepo;
    private final PdfService pdfService;

    public InvoiceController(InvoiceRepository invoiceRepo, PdfService pdfService) {
        this.invoiceRepo = invoiceRepo;
        this.pdfService = pdfService;
    }

    @GetMapping
    public List<Invoice> findAll(
            @RequestParam(required = false) String cups,
            @RequestParam(required = false) String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaEmision) {

        LocalDate periodoInicio = null;
        if (period != null && !period.isBlank()) {
            if (!period.matches("\\d{4}-\\d{2}")) {
                throw new IllegalArgumentException("period must be YYYY-MM format");
            }
            periodoInicio = YearMonth.parse(period).atDay(1);
        }
        return invoiceRepo.findWithFilters(cups, periodoInicio, fechaEmision);
    }

    @GetMapping("/{id}")
    public Invoice findById(@PathVariable Long id) {
        Invoice inv = invoiceRepo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + id));
        // Eagerly load lines
        inv.getLines().size();
        return inv;
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) throws IOException {
        Invoice inv = invoiceRepo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + id));
        inv.getLines().size();
        byte[] pdfBytes = pdfService.generateInvoicePdf(inv);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + inv.getNumeroFactura() + ".pdf\"")
            .contentType(MediaType.APPLICATION_PDF)
            .body(pdfBytes);
    }
}
