package com.careflow.service;

import com.careflow.dto.PatientResponse;
import com.careflow.dto.PatientRequest;
import com.careflow.dto.AppointmentResponse;

import java.util.List;
import java.util.Optional;

public interface PatientService {
    PatientResponse createPatient(PatientRequest request);
    PatientResponse getPatientById(Long id);
    List<PatientResponse> getAllPatients();
    PatientResponse getPatientByNumber(String patientNumber);
    List<PatientResponse> searchPatients(String keyword);
    PatientResponse updatePatient(Long id, PatientRequest request);
    void deletePatient(Long id);
    PatientResponse getCurrentPatient();
    List<AppointmentResponse> getAppointmentsByPatient(Long patientId);
}