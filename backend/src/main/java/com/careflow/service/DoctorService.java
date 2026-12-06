package com.careflow.service;

import com.careflow.dto.DoctorResponse;

import java.time.LocalDateTime;
import java.util.List;

public interface DoctorService {
    DoctorResponse createDoctor(CreateDoctorRequest request);
    DoctorResponse getDoctorById(Long id);
    List<DoctorResponse> getAllDoctors();
    List<DoctorResponse> getDoctorsByDepartment(Long departmentId);
    List<DoctorResponse> searchDoctors(String keyword);
    DoctorResponse updateDoctor(Long id, CreateDoctorRequest request);
    void deleteDoctor(Long id);
    List<DoctorResponse> getAvailableDoctors(LocalDateTime startTime, LocalDateTime endTime);

    record CreateDoctorRequest(
        String username,
        String email,
        String firstName,
        String lastName,
        String specialization,
        Long departmentId,
        String qualifications,
        Integer experienceYears,
        Double consultationFee,
        String phone,
        String password
    ) {}
}