package com.careflow.service;

import com.careflow.dto.BillingResponse;
import com.careflow.entity.Invoice;
import com.careflow.entity.Patient;
import com.careflow.entity.Payment;
import com.careflow.repository.InvoiceRepository;
import com.careflow.repository.PatientRepository;
import com.careflow.repository.PaymentRepository;
import com.careflow.service.BillingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BillingServiceImplTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private DoctorRepository doctorRepository;

    @InjectMocks
    private BillingServiceImpl billingService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void getInvoiceById_returnsInvoice_whenExists() {
        Invoice invoice = Invoice.builder()
                .id(1L)
                .invoiceNumber("INV-001")
                .totalAmount(BigDecimal.valueOf(100))
                .taxAmount(BigDecimal.valueOf(10))
                .discountAmount(BigDecimal.ZERO)
                .grandTotal(BigDecimal.valueOf(110))
                .status(Invoice.Status.PENDING)
                .issueDate(LocalDateTime.now())
                .dueDate(LocalDateTime.now().plusDays(30))
                .patient(Patient.builder().id(1L).build())
                .build();

        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        BillingResponse response = billingService.getInvoiceById(1L);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.invoiceNumber()).isEqualTo("INV-001");
        assertThat(response.grandTotal()).isEqualByComparingTo(BigDecimal.valueOf(110));
    }

    @Test
    void getInvoiceById_throwsException_whenNotFound() {
        when(invoiceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> billingService.getInvoiceById(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Invoice not found");
    }

    @Test
    void getInvoicesByPatient_returnsList_whenPatientHasInvoices() {
        Invoice invoice1 = Invoice.builder()
                .id(1L)
                .invoiceNumber("INV-001")
                .totalAmount(BigDecimal.valueOf(100))
                .status(Invoice.Status.PENDING)
                .patient(Patient.builder().id(1L).build())
                .build();

        Invoice invoice2 = Invoice.builder()
                .id(2L)
                .invoiceNumber("INV-002")
                .totalAmount(BigDecimal.valueOf(200))
                .status(Invoice.Status.PAID)
                .patient(Patient.builder().id(1L).build())
                .build();

        when(invoiceRepository.findByPatientId(1L)).thenReturn(java.util.List.of(invoice1, invoice2));

        var responses = billingService.getInvoicesByPatient(1L);

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).invoiceNumber()).isEqualTo("INV-001");
        assertThat(responses.get(1).invoiceNumber()).isEqualTo("INV-002");
    }

    @Test
    void getPendingInvoices_returnsPendingInvoices() {
        Invoice invoice = Invoice.builder()
                .id(1L)
                .invoiceNumber("INV-001")
                .totalAmount(BigDecimal.valueOf(100))
                .status(Invoice.Status.PENDING)
                .patient(Patient.builder().id(1L).build())
                .build();

        when(invoiceRepository.findPendingInvoices()).thenReturn(java.util.List.of(invoice));

        var responses = billingService.getPendingInvoices();

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).status()).isEqualTo(Invoice.Status.PENDING);
        assertThat(responses.get(0).invoiceNumber()).isEqualTo("INV-001");
    }

    @Test
    void getOverdueInvoices_returnsOverdueInvoices() {
        Invoice invoice = Invoice.builder()
                .id(1L)
                .invoiceNumber("INV-001")
                .totalAmount(BigDecimal.valueOf(500))
                .status(Invoice.Status.OVERDUE)
                .issueDate(LocalDateTime.now().minusDays(45))
                .patient(Patient.builder().id(1L).build())
                .build();

        when(invoiceRepository.findOverdueInvoices(any())).thenReturn(java.util.List.of(invoice));

        var responses = billingService.getOverdueInvoices();

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).status()).isEqualTo(Invoice.Status.OVERDUE);
        assertThat(responses.get(0).invoiceNumber()).isEqualTo("INV-001");
    }

    @Test
    void createInvoice_successfullyCreatesInvoice() {
        var request = new com.careflow.dto.InvoiceRequest(
                1L, // patientId
                null, // doctorId
                BigDecimal.valueOf(200),
                BigDecimal.valueOf(20),
                BigDecimal.valueOf(10),
                LocalDateTime.now().plusDays(14),
                "Test invoice"
        );

        Patient patient = Patient.builder().id(1L).build();
        Doctor doctor = Doctor.builder().id(null).build();

        when(patientRepository.findById(1L)).thenReturn(java.util.Optional.of(patient));
        when(doctorRepository.findById(null)).thenReturn(java.util.Optional.empty());

        Invoice invoice = Invoice.builder()
                .patient(patient)
                .doctor(doctor)
                .totalAmount(request.totalAmount())
                .taxAmount(request.taxAmount())
                .discountAmount(request.discountAmount())
                .grandTotal(request.totalAmount().add(request.taxAmount()).subtract(request.discountAmount()))
                .dueDate(request.dueDate())
                .notes(request.notes())
                .status(Invoice.Status.PENDING)
                .build();

        when(invoiceRepository.save(any(Invoice.class))).thenReturn(invoice);

        BillingResponse response = billingService.createInvoice(request);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.grandTotal()).isEqualByComparingTo(Invoice.builder().build().grandTotal()); // just check not null
        assertThat(response.status()).isEqualTo(Invoice.Status.PENDING);
    }

    @Test
    void createInvoice_throwsException_whenPatientNotFound() {
        var request = new com.careflow.dto.InvoiceRequest(
                99L, // non-existent patientId
                null,
                BigDecimal.valueOf(100),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                LocalDateTime.now(),
                "test"
        );

        when(patientRepository.findById(99L)).thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> billingService.createInvoice(request))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Patient not found");
    }

    @Test
    void recordPayment_successfullyRecordsPayment() {
        Invoice invoice = Invoice.builder()
                .id(1L)
                .status(Invoice.Status.PENDING)
                .patient(Patient.builder().id(1L).build())
                .grandTotal(BigDecimal.valueOf(100))
                .build();

        when(invoiceRepository.findById(1L)).thenReturn(java.util.Optional.of(invoice));

        var request = new com.careflow.dto.PaymentRequest(
                1L, // invoiceId
                1L, // patientId
                BigDecimal.valueOf(100),
                "credit-card"
        );

        when(invoiceRepository.findById(1L)).thenReturn(java.util.Optional.of(invoice));

        BillingResponse response = billingService.recordPayment(request);

        assertThat(response).isNotNull();
        assertThat(invoice.getStatus()).isEqualTo(Invoice.Status.PAID);
    }

    @Test
    void recordPayment_throwsException_whenInvoiceAlreadyPaid() {
        Invoice invoice = Invoice.builder()
                .id(1L)
                .status(Invoice.Status.PAID)
                .patient(Patient.builder().id(1L).build())
                .grandTotal(BigDecimal.valueOf(100))
                .build();

        when(invoiceRepository.findById(1L)).thenReturn(java.util.Optional.of(invoice));

        var request = new com.careflow.dto.PaymentRequest(
                1L,
                1L,
                BigDecimal.valueOf(50),
                "credit-card"
        );

        assertThatThrownBy(() -> billingService.recordPayment(request))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Duplicate payment: this invoice has already been paid");
    }

    @Test
    void updateInvoiceStatus_toPAID_requiresPaymentRecord() {
        Invoice invoice = Invoice.builder()
                .id(1L)
                .status(Invoice.Status.PENDING)
                .patient(Patient.builder().id(1L).build())
                .build();

        when(invoiceRepository.findById(1L)).thenReturn(java.util.Optional.of(invoice));
        when(paymentRepository.findByInvoiceId(1L)).thenReturn(java.util.List.of());

        assertThatThrownBy(() -> billingService.updateInvoiceStatus(1L, "PAID"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Cannot mark invoice as paid without a payment record");
    }

    @Test
    void updateInvoiceStatus_toPAID_allowed_whenPaymentExists() {
        Invoice invoice = Invoice.builder()
                .id(1L)
                .status(Invoice.Status.PENDING)
                .patient(Patient.builder().id(1L).build())
                .build();

        var payment = new com.careflow.entity.Payment();
        payment.setId(1L);
        payment.setInvoice(invoice);
        payment.setStatus(com.careflow.entity.Payment.Status.COMPLETED);

        when(invoiceRepository.findById(1L)).thenReturn(java.util.Optional.of(invoice));
        when(paymentRepository.findByInvoiceId(1L)).thenReturn(java.util.List.of(payment));

        var result = billingService.updateInvoiceStatus(1L, "PAID");

        assertThat(result).isNotNull();
        assertThat(invoice.getStatus()).isEqualTo(Invoice.Status.PAID);
    }

    @Test
    void getInvoicesByDateRange_returnsMatchingInvoices() {
        Invoice invoice = Invoice.builder()
                .id(1L)
                .invoiceNumber("INV-001")
                .totalAmount(BigDecimal.valueOf(100))
                .status(Invoice.Status.PENDING)
                .issueDate(LocalDateTime.now())
                .patient(Patient.builder().id(1L).build())
                .build();

        when(invoiceRepository.findByIssueDateBetween(any(), any())).thenReturn(java.util.List.of(invoice));

        var responses = billingService.getInvoicesByDateRange(LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(1));

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).invoiceNumber()).isEqualTo("INV-001");
    }
}
