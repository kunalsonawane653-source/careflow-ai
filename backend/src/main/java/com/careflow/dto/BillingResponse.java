package com.careflow.dto;

import com.careflow.entity.Invoice;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BillingResponse(
    Long id,
    String invoiceNumber,
    Long patientId,
    String patientName,
    Long doctorId,
    String doctorName,
    BigDecimal totalAmount,
    BigDecimal taxAmount,
    BigDecimal discountAmount,
    BigDecimal grandTotal,
    Invoice.Status status,
    LocalDateTime issueDate,
    LocalDateTime dueDate,
    Long totalPayments,
    BigDecimal amountPaid,
    BigDecimal balanceDue,
    String notes
) {
    public static BillingResponse from(Invoice invoice) {
        Long totalPayments = invoice.getPayments() != null
                ? invoice.getPayments().stream()
                    .mapToLong(p -> p.getAmountPaid().compareTo(BigDecimal.ZERO) > 0 ? 1L : 0L)
                    .sum()
                : 0L;

        BigDecimal amountPaid = invoice.getPayments() != null
                ? invoice.getPayments().stream()
                    .map(p -> p.getAmountPaid())
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                : BigDecimal.ZERO;

        BigDecimal balanceDue = invoice.getGrandTotal().subtract(amountPaid);

        return new BillingResponse(
            invoice.getId(),
            invoice.getInvoiceNumber(),
            invoice.getPatient().getId(),
            invoice.getPatient().getUser().getFirstName() + " " + invoice.getPatient().getUser().getLastName(),
            invoice.getDoctor() != null ? invoice.getDoctor().getId() : null,
            invoice.getDoctor() != null ? invoice.getDoctor().getUser().getFirstName() + " " + invoice.getDoctor().getUser().getLastName() : null,
            invoice.getTotalAmount(),
            invoice.getTaxAmount(),
            invoice.getDiscountAmount(),
            invoice.getGrandTotal(),
            invoice.getStatus(),
            invoice.getIssueDate(),
            invoice.getDueDate(),
            totalPayments,
            amountPaid,
            balanceDue,
            invoice.getNotes()
        );
    }
}