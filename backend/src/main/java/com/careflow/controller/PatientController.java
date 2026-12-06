package com.careflow.controller;

import com.careflow.dto.ApiResponse;
import com.careflow.dto.PatientResponse;
import com.careflow.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/patients")
public class PatientController {

    @Autowired
    private PatientService patientService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<ApiResponse> getCurrentPatient() {
        PatientResponse patient = patientService.getCurrentPatient();
        return ResponseEntity.ok(ApiResponse.success("Patient profile retrieved", patient));
    }

    @GetMapping("/{id}")
    @PreAuthorize("#{#id == authentication.principal.id} or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> getPatientById(@PathVariable Long id) {
        PatientResponse patient = patientService.getPatientById(id);
        return ResponseEntity.ok(ApiResponse.success("Patient retrieved", patient));
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR', 'RECEPTIONIST')")
    public ResponseEntity<ApiResponse> searchPatients(@RequestParam String keyword) {
        List<PatientResponse> patients = patientService.searchPatients(keyword);
        return ResponseEntity.ok(ApiResponse.success("Patients found", patients));
    }

    @GetMapping("/{id}/appointments")
    @PreAuthorize("#{#id == authentication.principal.id} or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> getPatientAppointments(@PathVariable Long id) {
        List<com.careflow.dto.AppointmentResponse> appointments = patientService.getAppointmentsByPatient(id);
        return ResponseEntity.ok(ApiResponse.success("Patient appointments retrieved", appointments));
    }
}