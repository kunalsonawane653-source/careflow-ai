package com.careflow.service.impl;

import com.careflow.dto.PatientResponse;
import com.careflow.dto.PatientRequest;
import com.careflow.dto.AppointmentResponse;
import com.careflow.entity.Patient;
import com.careflow.entity.Role;
import com.careflow.entity.User;
import com.careflow.repository.PatientRepository;
import com.careflow.repository.UserRepository;
import com.careflow.repository.AppointmentRepository;
import com.careflow.service.PatientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class PatientServiceImplTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AppointmentRepository appointmentRepository;

    @InjectMocks
    private PatientServiceImpl patientService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void createPatient_createsPatientAndUser() {
        var request = new PatientRequest(
                "John", "Doe", "john@example.com", "555-1234",
                null, "M", "123 Main St", "Jane Doe", "555-5678", "A+"
        );

        var role = Role.builder().name("PATIENT").build();
        var savedUser = User.builder()
                .id(1L)
                .username("john@example.com")
                .email("john@example.com")
                .passwordHash("hashed")
                .firstName("John")
                .lastName("Doe")
                .build();

        when(userRepository.existsByUsername("john@example.com")).thenReturn(false);
        when(userRepository.existsByEmail("john@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = patientService.createPatient(request);

        assertThat(response).isNotNull();
        assertThat(response.firstName()).isEqualTo("John");
        assertThat(response.lastName()).isEqualTo("Doe");
        assertThat(response.email()).isEqualTo("john@example.com");
        verify(patientRepository).save(any(Patient.class));
    }

    @Test
    void getPatientById_returnsPatient() {
        var role = Role.builder().name("PATIENT").build();
        var user = User.builder()
                .id(1L)
                .username("john@example.com")
                .email("john@example.com")
                .firstName("John")
                .lastName("Doe")
                .build();

        var patient = Patient.builder()
                .id(1L)
                .patientNumber("PAT-ABC123")
                .user(user)
                .build();

        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient));

        var response = patientService.getPatientById(1L);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.firstName()).isEqualTo("John");
    }

    @Test
    void getPatientById_throwsWhenNotFound() {
        when(patientRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> patientService.getPatientById(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Patient not found");
    }

    @Test
    void getAllPatients_returnsList() {
        var role = Role.builder().name("PATIENT").build();
        var user = User.builder()
                .id(1L)
                .username("john@example.com")
                .email("john@example.com")
                .firstName("John")
                .lastName("Doe")
                .build();

        var patient = Patient.builder()
                .id(1L)
                .patientNumber("PAT-ABC123")
                .user(user)
                .build();

        when(patientRepository.findAll()).thenReturn(List.of(patient));

        var responses = patientService.getAllPatients();

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).firstName()).isEqualTo("John");
    }
}