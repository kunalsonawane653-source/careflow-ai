package com.careflow.service;

import com.careflow.dto.AppointmentResponse;
import com.careflow.dto.AppointmentRequest;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentService {
    AppointmentResponse createAppointment(AppointmentRequest request);
    AppointmentResponse getAppointmentById(Long id);
    List<AppointmentResponse> getAppointmentsByPatient(Long patientId);
    List<AppointmentResponse> getAppointmentsByDoctor(Long doctorId);
    List<AppointmentResponse> getAppointmentsByDate(LocalDateTime start, LocalDateTime end);
    List<AppointmentResponse> getBookedAppointments();
    List<AppointmentResponse> getTodayAppointmentsForDoctor(Long doctorId);
    AppointmentResponse updateAppointment(Long id, AppointmentRequest request);
    AppointmentResponse rescheduleAppointment(Long id, LocalDateTime newDateTime);
    AppointmentResponse cancelAppointment(Long id);
    AppointmentResponse completeAppointment(Long id);
    void deleteAppointment(Long id);
}