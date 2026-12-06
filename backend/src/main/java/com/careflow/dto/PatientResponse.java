package com.careflow.dto;

import com.careflow.entity.Patient;
import java.time.LocalDate;

public record PatientResponse(
    Long id,
    String patientNumber,
    String firstName,
    String lastName,
    String email,
    String phone,
    LocalDate dateOfBirth,
    String gender,
    String address,
    String emergencyContactName,
    String emergencyContactPhone,
    String bloodGroup
) {
    public static PatientResponse from(Patient patient) {
        return new PatientResponse(
            patient.getId(),
            patient.getPatientNumber(),
            patient.getUser() != null ? patient.getUser().getFirstName() : null,
            patient.getUser() != null ? patient.getUser().getLastName() : null,
            patient.getUser() != null ? patient.getUser().getEmail() : null,
            patient.getUser() != null ? patient.getUser().getPhone() : null,
            patient.getDateOfBirth(),
            patient.getGender(),
            patient.getAddress(),
            patient.getEmergencyContactName(),
            patient.getEmergencyContactPhone(),
            patient.getBloodGroup()
        );
    }
}
