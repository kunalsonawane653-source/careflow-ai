package com.careflow.dto;

import com.careflow.entity.Appointment;

import java.time.LocalDateTime;

public record AppointmentResponse(
    Long id,
    Long patientId,
    String patientName,
    Long doctorId,
    String doctorName,
    LocalDateTime appointmentDatetime,
    Integer durationMinutes,
    Appointment.Status status,
    String reason,
    String notes,
    LocalDateTime createdAt
) {
    public static AppointmentResponse from(Appointment appointment) {
        return new AppointmentResponse(
            appointment.getId(),
            appointment.getPatient().getId(),
            appointment.getPatient().getUser().getFirstName() + " " + appointment.getPatient().getUser().getLastName(),
            appointment.getDoctor().getId(),
            appointment.getDoctor().getUser().getFirstName() + " " + appointment.getDoctor().getUser().getLastName(),
            appointment.getAppointmentDatetime(),
            appointment.getDurationMinutes(),
            appointment.getStatus(),
            appointment.getReason(),
            appointment.getNotes(),
            appointment.getCreatedAt()
        );
    }
}