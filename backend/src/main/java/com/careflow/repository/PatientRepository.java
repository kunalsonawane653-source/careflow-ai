package com.careflow.repository;

import com.careflow.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByPatientNumber(String patientNumber);
    Optional<Patient> findByUserId(Long userId);
    boolean existsByPatientNumber(String patientNumber);

    // Query methods to avoid N+1 query risk - push filtering to DB level
    List<Patient> findByPatientNumberContaining(String patientNumber);
    List<Patient> findByUserFirstNameContaining(String firstName);
    List<Patient> findByUserLastNameContaining(String lastName);
    List<Patient> findByPatientNumberContainingOrUserFirstNameContainingOrUserLastNameContaining(
            String patientNumber, String firstName, String lastName);
}
