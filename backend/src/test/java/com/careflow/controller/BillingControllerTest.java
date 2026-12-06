package com.careflow.controller;

import com.careflow.dto.ApiResponse;
import com.careflow.dto.BillingResponse;
import com.careflow.service.BillingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BillingControllerTest {

    @Mock
    private BillingService billingService;

    @InjectMocks
    private BillingController billingController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void createInvoice_returnsCreatedInvoice() {
        var request = new BillingController.CreateInvoiceRequest(
                1L, // patientId
                null, // doctorId
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(10),
                BigDecimal.ZERO,
                LocalDateTime.now().plusDays(30),
                "Test invoice"
        );

        var invoice = new BillingResponse(
                1L, "INV-001", 1L, "Patient Name", null, null,
                BigDecimal.valueOf(100), BigDecimal.valueOf(10), BigDecimal.ZERO,
                BigDecimal.valueOf(110), com.careflow.entity.Invoice.Status.PENDING,
                LocalDateTime.now(), LocalDateTime.now().plusDays(30),
                0L, BigDecimal.ZERO, BigDecimal.valueOf(110), "Test invoice"
        );

        when(billingService.createInvoice(any(BillingService.InvoiceRequest.class)))
                .thenReturn(invoice);

        var response = billingController.createInvoice(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = (ApiResponse) response.getBody();
        assertThat(body.isSuccess()).isTrue();
        var result = (BillingResponse) body.getData();
        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.invoiceNumber()).isEqualTo("INV-001");
    }

    @Test
    void getInvoiceById_returnsInvoice_whenExists() {
        var invoice = new BillingResponse(
                1L, "INV-001", 1L, "Patient Name", null, null,
                BigDecimal.valueOf(100), BigDecimal.valueOf(10), BigDecimal.ZERO,
                BigDecimal.valueOf(110), com.careflow.entity.Invoice.Status.PENDING,
                LocalDateTime.now(), LocalDateTime.now().plusDays(30),
                0L, BigDecimal.ZERO, BigDecimal.valueOf(110), "Test invoice"
        );

        when(billingService.getInvoiceById(1L)).thenReturn(invoice);

        var response = billingController.getInvoiceById(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = (ApiResponse) response.getBody();
        assertThat(body.isSuccess()).isTrue();
        var result = (BillingResponse) body.getData();
        assertThat(result.id()).isEqualTo(1L);
    }

    @Test
    void recordPayment_validatesPatientInvoiceOwnership() {
        // Arrange - invoice belongs to patient 1, but request is for patient 2
        var invoice = new BillingResponse(
                1L, "INV-001", 1L, "Patient One", null, null,
                BigDecimal.valueOf(100), BigDecimal.valueOf(10), BigDecimal.ZERO,
                BigDecimal.valueOf(110), com.careflow.entity.Invoice.Status.PENDING,
                LocalDateTime.now(), LocalDateTime.now().plusDays(30),
                0L, BigDecimal.ZERO, BigDecimal.valueOf(110), "Test invoice"
        );

        when(billingService.getInvoiceById(1L)).thenReturn(invoice);

        var request = new BillingController.PaymentRequestWrapper(
                1L, // invoiceId
                2L, // patientId - MISMATCH!
                BigDecimal.valueOf(100),
                "credit-card"
        );

        // Act
        var response = billingController.recordPayment(request);

        // Assert - should fail with 400
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        var body = (ApiResponse) response.getBody();
        assertThat(body.isSuccess()).isFalse();
        assertThat(body.getMessage()).contains("Patient ID must match the invoice's patient");

        // Verify billingService.recordPayment was NOT called
        verify(billingService, never()).recordPayment(any());
    }

    @Test
    void recordPayment_allowsPayment_whenPatientMatches() {
        // Arrange - invoice belongs to patient 1, request is for patient 1
        var invoice = new BillingResponse(
                1L, "INV-001", 1L, "Patient One", null, null,
                BigDecimal.valueOf(100), BigDecimal.valueOf(10), BigDecimal.ZERO,
                BigDecimal.valueOf(110), com.careflow.entity.Invoice.Status.PENDING,
                LocalDateTime.now(), LocalDateTime.now().plusDays(30),
                0L, BigDecimal.ZERO, BigDecimal.valueOf(110), "Test invoice"
        );

        var paymentResponse = new BillingResponse(
                2L, "PAY-001", 1L, "Patient One", null, null,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.valueOf(100), com.careflow.entity.Invoice.Status.PAID,
                LocalDateTime.now(), null,
                1L, BigDecimal.valueOf(100), BigDecimal.ZERO, "Test payment"
        );

        when(billingService.getInvoiceById(1L)).thenReturn(invoice);
        when(billingService.recordPayment(any(BillingService.PaymentRequest.class)))
                .thenReturn(paymentResponse);

        var request = new BillingController.PaymentRequestWrapper(
                1L, // invoiceId
                1L, // patientId - MATCH
                BigDecimal.valueOf(100),
                "credit-card"
        );

        // Act
        var response = billingController.recordPayment(request);

        // Assert
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = (ApiResponse) response.getBody();
        assertThat(body.isSuccess()).isTrue();
        verify(billingService).recordPayment(any(BillingService.PaymentRequest.class));
    }

    @Test
    void getInvoicesByPatient_returnsPatientInvoices() {
        var invoice = new BillingResponse(
                1L, "INV-001", 1L, "Patient Name", null, null,
                BigDecimal.valueOf(100), BigDecimal.valueOf(10), BigDecimal.ZERO,
                BigDecimal.valueOf(110), com.careflow.entity.Invoice.Status.PENDING,
                LocalDateTime.now(), LocalDateTime.now().plusDays(30),
                0L, BigDecimal.ZERO, BigDecimal.valueOf(110), "Test invoice"
        );

        when(billingService.getInvoicesByPatient(1L)).thenReturn(java.util.List.of(invoice));

        var response = billingController.getInvoicesByPatient(1L);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = (ApiResponse) response.getBody();
        assertThat(body.isSuccess()).isTrue();
        var results = (java.util.List<?>) body.getData();
        assertThat(results).hasSize(1);
    }

    @Test
    void getPendingInvoices_returnsPendingInvoices() {
        var invoice = new BillingResponse(
                1L, "INV-001", 1L, "Patient Name", null, null,
                BigDecimal.valueOf(100), BigDecimal.valueOf(10), BigDecimal.ZERO,
                BigDecimal.valueOf(110), com.careflow.entity.Invoice.Status.PENDING,
                LocalDateTime.now(), LocalDateTime.now().plusDays(30),
                0L, BigDecimal.ZERO, BigDecimal.valueOf(110), "Test invoice"
        );

        when(billingService.getPendingInvoices()).thenReturn(java.util.List.of(invoice));

        var response = billingController.getPendingInvoices();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = (ApiResponse) response.getBody();
        assertThat(body.isSuccess()).isTrue();
    }

    @Test
    void getOverdueInvoices_returnsOverdueInvoices() {
        var invoice = new BillingResponse(
                1L, "INV-001", 1L, "Patient Name", null, null,
                BigDecimal.valueOf(100), BigDecimal.valueOf(10), BigDecimal.ZERO,
                BigDecimal.valueOf(110), com.careflow.entity.Invoice.Status.OVERDUE,
                LocalDateTime.now().minusDays(45), LocalDateTime.now().minusDays(15),
                0L, BigDecimal.ZERO, BigDecimal.valueOf(110), "Overdue invoice"
        );

        when(billingService.getOverdueInvoices()).thenReturn(java.util.List.of(invoice));

        var response = billingController.getOverdueInvoices();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = (ApiResponse) response.getBody();
        assertThat(body.isSuccess()).isTrue();
    }
}
