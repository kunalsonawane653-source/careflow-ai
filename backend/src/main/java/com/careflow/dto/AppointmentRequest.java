package com.careflow.dto;

import java.time.LocalDateTime;

public record AppointmentRequest(
    Long patientId,
    Long doctorId,
    LocalDateTime appointmentDatetime,
    Integer durationMinutes,
    String reason,
    String notes
) {}