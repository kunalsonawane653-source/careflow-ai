package com.careflow.service;

import com.careflow.dto.DoctorResponse;
import com.careflow.entity.Doctor;
import com.careflow.repository.DoctorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class DoctorServiceImplTest {

    @Mock
    private DoctorRepository doctorRepository;

    @InjectMocks
    private com.careflow.service.impl.DoctorServiceImpl doctorService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void findById_returnsDoctor_whenExists() {
        Doctor doctor = Doctor.builder()
                .id(1L)
                .specialization("Cardiology")
                .build();

        when(doctorRepository.findById(1L)).thenReturn(java.util.Optional.of(doctor));

        com.careflow.dto.DoctorResponse response = doctorService.findById(1L);

        assertThat(response).isNotNull();
        assertThat(response.specialization()).isEqualTo("Cardiology");
    }

    @Test
    void findById_throwsException_whenNotFound() {
        when(doctorRepository.findById(99L)).thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> doctorService.findById(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Doctor not found");
    }

    @Test
    void findAll_returnsAllDoctors() {
        Doctor d1 = Doctor.builder().id(1L).specialization("Cardiology").build();
        Doctor d2 = Doctor.builder().id(2L).specialization("Neurology").build();

        when(doctorRepository.findAll()).thenReturn(java.util.List.of(d1, d2));

        var results = doctorService.findAll();

        assertThat(results).hasSize(2);
    }

    @Test
    void getAvailableDoctors_returnsAvailableDoctors() {
        Doctor d1 = Doctor.builder().id(1L).specialization("Cardiology").build();
        Doctor d2 = Doctor.builder().id(2L).specialization("Neurology").build();

        when(doctorRepository.findByIsAvailableTrue()).thenReturn(java.util.List.of(d1, d2));

        var results = doctorService.getAvailableDoctors();

        assertThat(results).hasSize(2);
    }
}
