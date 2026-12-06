package com.careflow.repository;

import com.careflow.entity.AiPrediction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.time.LocalDateTime;

@Repository
public interface AiPredictionRepository extends JpaRepository<AiPrediction, Long> {

    @Query("SELECT a FROM AiPrediction a WHERE a.appointment.id = :appointmentId")
    List<AiPrediction> findByAppointmentId(@Param("appointmentId") Long appointmentId);

    @Query("SELECT a FROM AiPrediction a WHERE a.predictionType = :type")
    List<AiPrediction> findByPredictionType(@Param("type") AiPrediction.PredictionType type);

    @Query("SELECT a FROM AiPrediction a WHERE a.createdAt >= :startDate")
    List<AiPrediction> findByCreatedAtAfter(@Param("startDate") LocalDateTime startDate);

    @Query("SELECT a FROM AiPrediction a WHERE a.accuracyScore >= :minAccuracy ORDER BY a.createdAt DESC")
    List<AiPrediction> findHighAccuracyPredictions(@Param("minAccuracy") Double minAccuracy);
}