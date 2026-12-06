package com.careflow.service.impl;

import com.careflow.dto.BillingResponse;
import com.careflow.entity.Doctor;
import com.careflow.entity.Invoice;
import com.careflow.entity.Patient;
import com.careflow.entity.Payment;
import com.careflow.repository.DoctorRepository;
import com.careflow.repository.InvoiceRepository;
import com.careflow.repository.PatientRepository;
import com.careflow.repository.PaymentRepository;
import com.careflow.service.BillingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class BillingServiceImpl implements BillingService {

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private DoctorRepository doctorRepository;

    @Override
    public BillingResponse createInvoice(InvoiceRequest request) {
        Patient patient = patientRepository.findById(request.patientId())
                .orElseThrow(() -> new RuntimeException("Patient not found"));

        Doctor doctor = null;
        if (request.doctorId() != null) {
            doctor = doctorRepository.findById(request.doctorId())
                    .orElseThrow(() -> new RuntimeException("Doctor not found"));
        }

        Invoice invoice = Invoice.builder()
                .patient(patient)
                .doctor(doctor)
                .totalAmount(request.totalAmount())
                .taxAmount(request.taxAmount())
                .discountAmount(request.discountAmount())
                .grandTotal(request.totalAmount()
                        .add(request.taxAmount())
                        .subtract(request.discountAmount()))
                .dueDate(request.dueDate())
                .notes(request.notes())
                .status(Invoice.Status.PENDING)
                .build();

        Invoice saved = invoiceRepository.save(invoice);
        return BillingResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public BillingResponse getInvoiceById(Long id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));
        return BillingResponse.from(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BillingResponse> getInvoicesByPatient(Long patientId) {
        return invoiceRepository.findByPatientId(patientId).stream()
                .map(BillingResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<BillingResponse> getPendingInvoices() {
        return invoiceRepository.findPendingInvoices().stream()
                .map(BillingResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<BillingResponse> getOverdueInvoices() {
        return invoiceRepository.findOverdueInvoices(LocalDateTime.now()).stream()
                .map(BillingResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    public BillingResponse updateInvoiceStatus(Long id, String status) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        if (Invoice.Status.PAID.name().equalsIgnoreCase(status)) {
            boolean hasPayment = !paymentRepository.findByInvoiceId(id).isEmpty();
            if (!hasPayment) {
                throw new RuntimeException("Cannot mark invoice as paid without a payment record");
            }
        }

        invoice.setStatus(Invoice.Status.valueOf(status.toUpperCase()));
        Invoice updated = invoiceRepository.save(invoice);
        return BillingResponse.from(updated);
    }

    @Override
    public BillingResponse recordPayment(PaymentRequest request) {
        Invoice invoice = invoiceRepository.findById(request.invoiceId())
                .orElseThrow(() -> new RuntimeException("Invoice not found"));

        // Prevent duplicate payment: invoice already fully paid
        if (invoice.getStatus() == Invoice.Status.PAID) {
            throw new RuntimeException("Duplicate payment: this invoice has already been paid");
        }

        Payment payment = Payment.builder()
                .invoice(invoice)
                .patient(invoice.getPatient())
                .amountPaid(request.amountPaid())
                .paymentMethod(Payment.PaymentMethod.valueOf(request.paymentMethod().toUpperCase()))
                .transactionId(request.transactionId())
                .status(Payment.Status.COMPLETED)
                .paymentDate(LocalDateTime.now())
                .build();

        paymentRepository.save(payment);

        // Update invoice status to PAID if full amount covered
        if (request.amountPaid().compareTo(invoice.getGrandTotal()) >= 0) {
            invoice.setStatus(Invoice.Status.PAID);
            invoiceRepository.save(invoice);
        }

        return BillingResponse.from(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BillingResponse> getInvoicesByDateRange(LocalDateTime start, LocalDateTime end) {
        return invoiceRepository.findByIssueDateRange(start, end).stream()
                .map(BillingResponse::from)
                .collect(Collectors.toList());
    }
}
