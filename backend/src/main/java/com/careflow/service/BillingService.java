package com.careflow.service;

import com.careflow.dto.BillingResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface BillingService {
    BillingResponse createInvoice(InvoiceRequest request);
    BillingResponse getInvoiceById(Long id);
    List<BillingResponse> getInvoicesByPatient(Long patientId);
    List<BillingResponse> getPendingInvoices();
    List<BillingResponse> getOverdueInvoices();
    BillingResponse updateInvoiceStatus(Long id, String status);
    BillingResponse recordPayment(PaymentRequest request);
    List<BillingResponse> getInvoicesByDateRange(LocalDateTime start, LocalDateTime end);

    record InvoiceRequest(
        Long patientId,
        Long doctorId,
        BigDecimal totalAmount,
        BigDecimal taxAmount,
        BigDecimal discountAmount,
        LocalDateTime dueDate,
        String notes
    ) {}

    record PaymentRequest(
        Long invoiceId,
        Long patientId,
        BigDecimal amountPaid,
        String paymentMethod,
        String transactionId
    ) {}
}