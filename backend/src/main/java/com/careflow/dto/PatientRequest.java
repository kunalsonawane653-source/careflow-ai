package com.careflow.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PatientRequest(
    @NotBlank String firstName,
    @NotBlank String lastName,
    @NotBlank @Email String email,
    @NotBlank @Size(max = 20) String phone,
    LocalDate dateOfBirth,
    @Size(max = 10) String gender,
    String address,
    String emergencyContactName,
    String emergencyContactPhone,
    String bloodGroup
) {
    public static PatientRequest of(String firstName, String lastName, String email,
            String phone, LocalDate dateOfBirth, String gender,
            String address, String emergencyContactName,
            String emergencyContactPhone, String bloodGroup) {
        return new PatientRequest(
            firstName, lastName, email, phone, dateOfBirth, gender,
            address, emergencyContactName, emergencyContactPhone, bloodGroup
        );
    }
}
