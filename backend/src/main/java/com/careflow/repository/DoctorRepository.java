package com.careflow.repository;

import com.careflow.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    Optional<Doctor> findByDoctorNumber(String doctorNumber);
    boolean existsByDoctorNumber(String doctorNumber);

    @Query("SELECT d FROM Doctor d WHERE d.department.id = :departmentId")
    List<Doctor> findByDepartmentId(@Param("departmentId") Long departmentId);

    @Query("SELECT d FROM Doctor d JOIN d.user u WHERE u.username = :username")
    Optional<Doctor> findByUsername(@Param("username") String username);
}