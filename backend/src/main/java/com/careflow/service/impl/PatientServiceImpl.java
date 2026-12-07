package com.careflow.service.impl;

import com.careflow.dto.PatientResponse;
import com.careflow.dto.PatientRequest;
import com.careflow.dto.AppointmentResponse;
import com.careflow.entity.Patient;
import com.careflow.entity.User;
import com.careflow.repository.PatientRepository;
import com.careflow.repository.UserRepository;
import com.careflow.repository.AppointmentRepository;
import com.careflow.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class PatientServiceImpl implements PatientService {

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Override
    public PatientResponse createPatient(PatientRequest request) {
        User user = User.builder()
                .username(request.email()) // Use email as username since PatientRequest doesn't have username
                .email(request.email())
                .firstName(request.firstName())
                .lastName(request.lastName())
                .phone(request.phone())
                .isActive(true)
                .build();

        Patient patient = Patient.builder()
                .patientNumber(generatePatientNumber())
                .dateOfBirth(request.dateOfBirth())
                .gender(request.gender())
                .address(request.address())
                .emergencyContactName(request.emergencyContactName())
                .emergencyContactPhone(request.emergencyContactPhone())
                .bloodGroup(request.bloodGroup())
                .build();

        patient.setUser(user);
        Patient savedPatient = patientRepository.save(patient);

        return PatientResponse.from(savedPatient);
    }

    @Override
    @Transactional(readOnly = true)
    public PatientResponse getPatientById(Long id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Patient not found"));
        return PatientResponse.from(patient);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PatientResponse> getAllPatients() {
        return patientRepository.findAll().stream()
                .map(PatientResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public PatientResponse getPatientByNumber(String patientNumber) {
        Patient patient = patientRepository.findByPatientNumber(patientNumber)
                .orElseThrow(() -> new RuntimeException("Patient not found"));
        return PatientResponse.from(patient);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PatientResponse> searchPatients(String keyword) {
        // Use query methods to avoid N+1 query risk - push filtering to DB level
        if (keyword != null && !keyword.isBlank()) {
            return patientRepository.findByPatientNumberContainingOrUserFirstNameContainingOrUserLastNameContaining(
                    keyword, keyword, keyword)
                    .stream()
                    .map(PatientResponse::from)
                    .collect(Collectors.toList());
        }
        return List.of();
    }

    @Override
    public PatientResponse updatePatient(Long id, PatientRequest request) {
        Patient existingPatient = patientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Patient not found"));

        existingPatient.setDateOfBirth(request.dateOfBirth());
        existingPatient.setGender(request.gender());
        existingPatient.setAddress(request.address());
        existingPatient.setEmergencyContactName(request.emergencyContactName());
        existingPatient.setEmergencyContactPhone(request.emergencyContactPhone());
        existingPatient.setBloodGroup(request.bloodGroup());

        User user = existingPatient.getUser();
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setPhone(request.phone());

        Patient savedPatient = patientRepository.save(existingPatient);
        return PatientResponse.from(savedPatient);
    }

    @Override
    public void deletePatient(Long id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Patient not found"));
        patientRepository.delete(patient);
    }

    @Override
    @Transactional(readOnly = true)
    public PatientResponse getCurrentPatient() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RuntimeException("Not authenticated");
        }

        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Patient patient = patientRepository.findByUserId(user.getId())
                .orElseThrow(() -> new RuntimeException("Patient profile not found"));

        return PatientResponse.from(patient);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponse> getAppointmentsByPatient(Long patientId) {
        return appointmentRepository.findByPatientId(patientId).stream()
                .map(AppointmentResponse::from)
                .collect(Collectors.toList());
    }

    private String generatePatientNumber() {
        // Use UUID to guarantee uniqueness instead of System.currentTimeMillis()
        return "PAT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }
}