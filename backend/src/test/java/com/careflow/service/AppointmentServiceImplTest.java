package com.careflow.service;

import com.careflow.dto.AppointmentRequest;
import com.careflow.dto.AppointmentResponse;
import com.careflow.entity.Appointment;
import com.careflow.entity.Doctor;
import com.careflow.entity.Patient;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.DoctorRepository;
import com.careflow.repository.PatientRepository;
import com.careflow.service.AppointmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AppointmentServiceImplTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private PatientRepository patientRepository;

    @InjectMocks
    private com.careflow.service.impl.AppointmentServiceImpl appointmentService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void createAppointment_createsAppointment() {
        var request = new com.careflow.dto.AppointmentRequest(
                1L, // patientId
                1L, // doctorId
                LocalDate.now().plusDays(7),
                "Follow-up consultation"
        );

        Patient patient = Patient.builder().id(1L).build();
        Doctor doctor = Doctor.builder().id(1L).firstName("Dr. Smith").build();

        when(patientRepository.findById(1L)).thenReturn(java.util.Optional.of(patient));
        when(doctorRepository.findById(1L)).thenReturn(java.util.Optional.of(doctor));
        when(appointmentRepository.save(any(com.careflow.entity.Appointment.class))).thenAnswer(invocation -> {
            com.careflow.entity.Appointment a = invocation.getArgument(0);
            a.setId(1L);
            return a;
        });

        com.careflow.service.AppointmentService service = new com.careflow.service.impl.AppointmentServiceImpl(doctorRepository, patientRepository, appointmentRepository);
        com.careflow.dto.AppointmentResponse response = service.createAppointment(request);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(1L);
    }

    @Test
    void getAppointmentById_returnsAppointment_whenExists() {
        com.careflow.entity.Appointment appointment = com.careflow.entity.Appointment.builder()
                .id(1L)
                .patient(Patient.builder().id(1L).build())
                .doctor(Doctor.builder().id(1L).build())
                .date(LocalDate.now().plusDays(7))
                .reason("Follow-up consultation")
                .status(com.careflow.entity.Appointment.Status.SCHEDULED)
                .build();

        when(appointmentRepository.findById(1L)).thenReturn(java.util.Optional.of(appointment));

        com.careflow.service.AppointmentService service = new com.careflow.service.impl.AppointmentServiceImpl(doctorRepository, patientRepository, appointmentRepository);
        com.careflow.dto.AppointmentResponse response = service.getAppointmentById(1L);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(1L);
    }

    @Test
    void getAppointmentById_throwsException_whenNotFound() {
        when(appointmentRepository.findById(99L)).thenReturn(java.util.Optional.empty());

        com.careflow.service.AppointmentService service = new com.careflow.service.impl.AppointmentServiceImpl(doctorRepository, patientRepository, appointmentRepository);

        assertThatThrownBy(() -> service.getAppointmentById(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Appointment not found");
    }
}
