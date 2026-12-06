package com.careflow.repository;

import com.careflow.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Query("SELECT n FROM Notification n WHERE n.patient.id = :patientId")
    List<Notification> findByPatientId(@Param("patientId") Long patientId);

    @Query("SELECT n FROM Notification n WHERE n.doctor.id = :doctorId")
    List<Notification> findByDoctorId(@Param("doctorId") Long doctorId);

    @Query("SELECT n FROM Notification n WHERE n.status = 'PENDING'")
    List<Notification> findPendingNotifications();

    @Query("SELECT n FROM Notification n WHERE n.status = 'SENT'")
    List<Notification> findSentNotifications();

    @Query("SELECT n FROM Notification n WHERE n.notificationType = :type")
    List<Notification> findByNotificationType(@Param("type") Notification.NotificationType type);

    @Query("SELECT n FROM Notification n WHERE n.channel = :channel")
    List<Notification> findByChannel(@Param("channel") Notification.Channel channel);
}