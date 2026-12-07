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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class DoctorServiceImpl implements DoctorService {

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private DoctorAvailabilityRepository availabilityRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Override
    public DoctorResponse createDoctor(CreateDoctorRequest request) {
        User user = User.builder()
                .username(request.username())
                .email(request.email())
                .firstName(request.firstName())
                .lastName(request.lastName())
                .phone(request.phone())
                .passwordHash(passwordEncoder.encode(request.password()))
                .isActive(true)
                .build();

        userRepository.save(user);

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new RuntimeException("Department not found"));

        Doctor doctor = Doctor.builder()
                .user(user)
                .doctorNumber("DOC-" + System.currentTimeMillis() % 1000000)
                .specialization(request.specialization())
                .department(department)
                .qualifications(request.qualifications())
                .experienceYears(request.experienceYears())
                .consultationFee(request.consultationFee())
                .build();

        Role doctorRole = roleRepository.findByName("DOCTOR")
                .orElseThrow(() -> new RuntimeException("DOCTOR role not found"));
        user.addRole(doctorRole);

        Doctor savedDoctor = doctorRepository.save(doctor);
        return DoctorResponse.from(savedDoctor);
    }

    @Override
    @Transactional(readOnly = true)
    public DoctorResponse getDoctorById(Long id) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Doctor not found"));
        return DoctorResponse.from(doctor);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoctorResponse> getAllDoctors() {
        return doctorRepository.findAll().stream()
                .map(DoctorResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoctorResponse> getDoctorsByDepartment(Long departmentId) {
        return doctorRepository.findByDepartmentId(departmentId).stream()
                .map(DoctorResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoctorResponse> searchDoctors(String keyword) {
        return doctorRepository.findAll().stream()
                .filter(d -> d.getUser() != null && Boolean.TRUE.equals(d.getUser().getIsActive()))
                .filter(d -> keyword == null || keyword.isBlank() ||
                        contains(d.getSpecialization(), keyword) ||
                        contains(d.getUser().getFirstName(), keyword) ||
                        contains(d.getUser().getLastName(), keyword))
                .map(DoctorResponse::from)
                .collect(Collectors.toList());
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase().contains(keyword.toLowerCase());
    }

    @Override
    public DoctorResponse updateDoctor(Long id, CreateDoctorRequest request) {
        Doctor existingDoctor = doctorRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Doctor not found"));

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new RuntimeException("Department not found"));

        existingDoctor.setSpecialization(request.specialization());
        existingDoctor.setDepartment(department);
        existingDoctor.setQualifications(request.qualifications());
        existingDoctor.setExperienceYears(request.experienceYears());
        existingDoctor.setConsultationFee(request.consultationFee());

        User user = existingDoctor.getUser();
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setEmail(request.email());
        user.setPhone(request.phone());

        Doctor savedDoctor = doctorRepository.save(existingDoctor);
        return DoctorResponse.from(savedDoctor);
    }

    @Override
    public void deleteDoctor(Long id) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Doctor not found"));
        doctorRepository.delete(doctor);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoctorResponse> getAvailableDoctors(LocalDateTime startTime, LocalDateTime endTime) {
        return doctorRepository.findAll().stream()
                .filter(d -> isDoctorAvailable(d, startTime, endTime))
                .map(DoctorResponse::from)
                .collect(Collectors.toList());
    }

    private boolean isDoctorAvailable(Doctor doctor, LocalDateTime start, LocalDateTime end) {
        if (doctor.getUser() == null || !doctor.getUser().getIsActive()) return false;
        // Get the doctor's availability entries
        List<DoctorAvailability> availabilities = availabilityRepository.findByDoctorId(doctor.getId());

        if (availabilities.isEmpty()) {
            // No specific availability set - doctor is not available by default
            // (requires explicit availability configuration)
            return false;
        }

        // Check each day in the date range
        LocalDate currentDate = start.toLocalDate();
        LocalDate endDate = end.toLocalDate();

        boolean foundAvailability = false;

        while (!currentDate.isAfter(endDate)) {
            DayOfWeek dayOfWeek = currentDate.getDayOfWeek();
            LocalTime startTime = start.toLocalTime();
            LocalTime endTime = end.toLocalTime();

            // Check if doctor has availability for this day of week
            List<DoctorAvailability> dayAvailabilities = availabilities.stream()
                    .filter(a -> a.getDayOfWeek() == dayOfWeek.getValue() && Boolean.TRUE.equals(a.getIsAvailable()))
                    .collect(Collectors.toList());

            if (dayAvailabilities.isEmpty()) {
                // No availability set for this day - doctor is not available
                currentDate = currentDate.plusDays(1);
                continue;
            }

            // Check if the requested time falls within any available window for this day
            for (DoctorAvailability availability : dayAvailabilities) {
                LocalTime windowStart = availability.getStartTime();
                LocalTime windowEnd = availability.getEndTime();

                // The appointment fits within this window if:
                // startTime >= windowStart AND endTime <= windowEnd
                if (!startTime.isBefore(windowStart) && !endTime.isAfter(windowEnd)) {
                    // Appointment overlaps with this availability window in some way
                    foundAvailability = true;
                    break;
                }
            }

            currentDate = currentDate.plusDays(1);
        }

        if (!foundAvailability) return false;
        return appointmentRepository.findBookedByDoctorId(doctor.getId()).stream()
                .noneMatch(appointment -> appointment.getAppointmentDatetime().isBefore(end)
                        && appointment.getAppointmentDatetime().plusMinutes(
                        appointment.getDurationMinutes() == null ? 30 : appointment.getDurationMinutes()).isAfter(start));
    }
}
