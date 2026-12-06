package com.careflow.dto;

import com.careflow.entity.Doctor;

public record DoctorResponse(
    Long id,
    String doctorNumber,
    String firstName,
    String lastName,
    String username,
    String email,
    String specialization,
    String departmentName,
    String qualifications,
    Integer experienceYears,
    Double consultationFee,
    String phone,
    Boolean isActive
) {
    public static DoctorResponse from(Doctor doctor) {
        return new DoctorResponse(
            doctor.getId(),
            doctor.getDoctorNumber(),
            doctor.getUser().getFirstName(),
            doctor.getUser().getLastName(),
            doctor.getUser().getUsername(),
            doctor.getUser().getEmail(),
            doctor.getSpecialization(),
            doctor.getDepartment() != null ? doctor.getDepartment().getName() : null,
            doctor.getQualifications(),
            doctor.getExperienceYears(),
            doctor.getConsultationFee(),
            doctor.getUser().getPhone(),
            doctor.getUser().getIsActive()
        );
    }
}