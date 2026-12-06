package com.careflow.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "ai_predictions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiPrediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "appointment_id")
    private Appointment appointment;

    @Column(name = "prediction_type", nullable = false, length = 50)
    @Enumerated(EnumType.STRING)
    private PredictionType predictionType;

    @Column(columnDefinition = "JSONB")
    private String predictedValue;

    @Column(columnDefinition = "JSONB")
    private String actualValue;

    @Column(name = "accuracy_score", precision = 5, scale = 4)
    private Double accuracyScore;

    @Column(name = "model_version", length = 50)
    private String modelVersion;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public enum PredictionType {
        NO_SHOW, DEMAND_FORECAST, WORKLOAD_ANALYSIS
    }
}