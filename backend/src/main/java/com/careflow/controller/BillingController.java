package com.careflow.controller;

import com.careflow.dto.ApiResponse;
import com.careflow.dto.BillingResponse;
import com.careflow.service.BillingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/billing")
public class BillingController {

    @Autowired
    private BillingService billingService;

    @PostMapping("/invoices")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR')")
    public ResponseEntity<ApiResponse> createInvoice(@RequestBody BillingService.InvoiceRequest request) {
        BillingResponse response = billingService.createInvoice(request);
        return ResponseEntity.ok(ApiResponse.success("Invoice created successfully", response));
    }

    @GetMapping("/invoices/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'PATIENT')")
    public ResponseEntity<ApiResponse> getInvoiceById(@PathVariable Long id) {
        BillingResponse response = billingService.getInvoiceById(id);
        return ResponseEntity.ok(ApiResponse.success("Invoice retrieved successfully", response));
    }

    @GetMapping("/invoices/patient/{patientId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PATIENT')")
    public ResponseEntity<ApiResponse> getInvoicesByPatient(@PathVariable Long patientId) {
        List<BillingResponse> invoices = billingService.getInvoicesByPatient(patientId);
        return ResponseEntity.ok(ApiResponse.success("Invoices retrieved successfully", invoices));
    }

    @GetMapping("/invoices/pending")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<ApiResponse> getPendingInvoices() {
        List<BillingResponse> invoices = billingService.getPendingInvoices();
        return ResponseEntity.ok(ApiResponse.success("Pending invoices retrieved successfully", invoices));
    }

    @GetMapping("/invoices/overdue")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<ApiResponse> getOverdueInvoices() {
        List<BillingResponse> invoices = billingService.getOverdueInvoices();
        return ResponseEntity.ok(ApiResponse.success("Overdue invoices retrieved successfully", invoices));
    }

    @GetMapping("/invoices/date-range")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<ApiResponse> getInvoicesByDateRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        List<BillingResponse> invoices = billingService.getInvoicesByDateRange(start, end);
        return ResponseEntity.ok(ApiResponse.success("Invoices retrieved successfully", invoices));
    }

    @PatchMapping("/invoices/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<ApiResponse> updateInvoiceStatus(@PathVariable Long id,
                                                            @RequestParam String status) {
        BillingResponse response = billingService.updateInvoiceStatus(id, status);
        return ResponseEntity.ok(ApiResponse.success("Invoice status updated successfully", response));
    }

    @PostMapping("/payments")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    public ResponseEntity<ApiResponse> recordPayment(@RequestBody PaymentRequestWrapper request) {
        // Validate that patientId matches the invoice's patient - prevents billing
        // a patient's invoice by unauthorized users (ADMIN/RECEPTIONIST can still
        // bill any patient, but we verify the invoice exists and belongs to that patient)
        BillingResponse invoice = billingService.getInvoiceById(request.invoiceId());
        if (!invoice.patientId().equals(request.patientId())) {
            return ResponseEntity
                    .badRequest()
                    .body(ApiResponse.fail("Patient ID must match the invoice's patient"));
        }
        BillingResponse response = billingService.recordPayment(new BillingService.PaymentRequest(
                request.invoiceId(),
                request.patientId(),
                request.amountPaid(),
                request.paymentMethod(),
                request.transactionId()
        ));
        return ResponseEntity.ok(ApiResponse.success("Payment recorded successfully", response));
    }

    @GetMapping("/reports/revenue")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> getRevenueReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        List<BillingResponse> invoices = billingService.getInvoicesByDateRange(start, end);
        BigDecimal totalRevenue = invoices.stream()
                .map(BillingResponse::grandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return ResponseEntity.ok(ApiResponse.success("Revenue report",
                new RevenueReport(invoices.size(), totalRevenue)));
    }

    record PaymentRequestWrapper(
        Long invoiceId,
        Long patientId,
        BigDecimal amountPaid,
        String paymentMethod,
        String transactionId
    ) {}

    record RevenueReport(int totalInvoices, BigDecimal totalRevenue) {}
}