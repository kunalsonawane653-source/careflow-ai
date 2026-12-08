package com.careflow.service.impl;

import com.careflow.dto.DoctorResponse;
import com.careflow.entity.*;
import com.careflow.repository.DoctorRepository;
import com.careflow.repository.DoctorAvailabilityRepository;
import com.careflow.repository.DepartmentRepository;
import com.careflow.repository.RoleRepository;
import com.careflow.repository.UserRepository;
import com.careflow.repository.AppointmentRepository;
import com.careflow.service.DoctorService;
import com.careflow.service.DoctorService.CreateDoctorRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DoctorServiceImplTest {

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private DoctorAvailabilityRepository availabilityRepository;

    @Mock
    private AppointmentRepository appointmentRepository;

    @InjectMocks
    private DoctorServiceImpl doctorService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void createDoctor_createsDoctorAndUser() {
        var request = new CreateDoctorRequest(
                "dr.smith", "dr.smith@hospital.com", "John", "Smith",
                "Cardiology", 1L, "MD", 10, 200.0, "555-1234", "password123"
        );

        var role = Role.builder().name("DOCTOR").build();
        var department = Department.builder().id(1L).name("Cardiology").build();
        var savedUser = User.builder()
                .id(1L)
                .username("dr.smith")
                .email("dr.smith@hospital.com")
                .firstName("John")
                .lastName("Smith")
                .build();

        when(userRepository.existsByUsername("dr.smith")).thenReturn(false);
        when(userRepository.existsByEmail("dr.smith@hospital.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(roleRepository.findByName("DOCTOR")).thenReturn(Optional.of(Role.builder().name("DOCTOR").build()));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(doctorRepository.save(any(Doctor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = doctorService.createDoctor(request);

        assertThat(response).isNotNull();
        assertThat(response.firstName()).isEqualTo("John");
        assertThat(response.lastName()).isEqualTo("Smith");
        assertThat(response.specialization()).isEqualTo("Cardiology");
        verify(doctorRepository).save(any(Doctor.class));
    }

    @Test
    void getDoctorById_returnsDoctor() {
        var role = Role.builder().name("DOCTOR").build();
        var user = User.builder()
                .id(1L)
                .username("dr.smith")
                .email("dr.smith@hospital.com")
                .firstName("John")
                .lastName("Smith")
                .build();

        var doctor = Doctor.builder()
                .id(1L)
                .doctorNumber("DOC-123456")
                .user(user)
                .specialization("Cardiology")
                .build();

        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));

        var response = doctorService.getDoctorById(1L);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.firstName()).isEqualTo("John");
    }

    @Test
    void getDoctorById_throwsWhenNotFound() {
        when(doctorRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> doctorService.getDoctorById(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Doctor not found");
    }

    @Test
    void getAllDoctors_returnsList() {
        var role = Role.builder().name("DOCTOR").build();
        var user = User.builder()
                .id(1L)
                .username("dr.smith")
                .email("dr.smith@hospital.com")
                .firstName("John")
                .lastName("Smith")
                .build();

        var doctor = Doctor.builder()
                .id(1L)
                .doctorNumber("DOC-123456")
                .user(user)
                .build();

        when(doctorRepository.findAll()).thenReturn(List.of(doctor));

        var responses = doctorService.getAllDoctors();

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).firstName()).isEqualTo("John");
    }
}