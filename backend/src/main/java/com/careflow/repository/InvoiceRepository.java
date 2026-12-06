package com.careflow.repository;

import com.careflow.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);
    boolean existsByInvoiceNumber(String invoiceNumber);

    @Query("SELECT i FROM Invoice i WHERE i.patient.id = :patientId")
    List<Invoice> findByPatientId(@Param("patientId") Long patientId);

    @Query("SELECT i FROM Invoice i WHERE i.status = 'PENDING'")
    List<Invoice> findPendingInvoices();

    @Query("SELECT i FROM Invoice i WHERE i.status = 'PAID'")
    List<Invoice> findPaidInvoices();

    @Query("SELECT i FROM Invoice i WHERE i.dueDate < :date AND i.status = 'PENDING'")
    List<Invoice> findOverdueInvoices(@Param("date") LocalDateTime date);

    @Query("SELECT i FROM Invoice i WHERE i.issueDate BETWEEN :start AND :end")
    List<Invoice> findByIssueDateRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}