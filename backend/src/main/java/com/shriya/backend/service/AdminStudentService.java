package com.shriya.backend.service;

import com.shriya.backend.dto.DocumentResponse;
import com.shriya.backend.dto.StudentSummaryResponse;
import com.shriya.backend.entity.StudentProfile;
import com.shriya.backend.entity.StudentRegistration;
import com.shriya.backend.entity.User;
import com.shriya.backend.enums.PaymentStatus;
import com.shriya.backend.enums.RegistrationStatus;
import com.shriya.backend.enums.Role;
import com.shriya.backend.repository.ApplicationRepository;
import com.shriya.backend.repository.StudentProfileRepository;
import com.shriya.backend.repository.StudentRegistrationRepository;
import com.shriya.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminStudentService {

    private final StudentProfileRepository studentRepository;
    private final ApplicationRepository applicationRepository;
    private final StudentRegistrationRepository registrationRepository;
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final DocumentService documentService;

    @Transactional(readOnly = true)
    public List<StudentSummaryResponse> getAllStudents() {
        return studentRepository.findAll().stream()
                .filter(this::hasPaidEnrollment)
                .map(this::summary)
                .sorted(Comparator.comparing(StudentSummaryResponse::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentSummaryResponse getStudent(Long id) {
        StudentProfile student = studentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        requirePaidEnrollment(student);
        return summary(student);
    }

    @Transactional
    public void resetPassword(Long studentId, String newPassword) {
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters");
        }
        StudentProfile student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        requirePaidEnrollment(student);
        User user = student.getUser();
        if (user == null) throw new IllegalArgumentException("Student account is not linked");
        String encoded = passwordEncoder.encode(newPassword);
        user.setPassword(encoded);
        userRepository.save(user);
        registrationRepository.findByUserId(user.getId()).ifPresent(registration -> {
            registration.setPasswordHash(encoded);
            registrationRepository.save(registration);
        });
    }

    @Transactional
    public DocumentResponse generateAcceptanceLetter(Long studentId) {
        StudentProfile student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        User user = student.getUser();
        if (user == null) throw new IllegalArgumentException("Student account is not linked");
        StudentRegistration registration = registrationRepository.findByUserId(user.getId()).orElse(null);
        if (registration == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "This student has no internship enrollment record, so an acceptance letter cannot be generated yet");
        }
        if (!isPaidActive(registration)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Payment is not completed; an acceptance letter cannot be generated yet");
        }
        return documentService.generateAcceptanceForAdmin(user.getId());
    }

    @Transactional
    public Map<String, Object> reconcileStudentRecords() {
        int linked = 0;
        int profilesUpdated = 0;
        int registrationNumbersIssued = 0;

        for (StudentRegistration registration : registrationRepository.findAll()) {
            if (!isPaidActive(registration)) continue;
            User user = registration.getUser();
            if (user == null && registration.getEmail() != null) {
                user = userRepository.findAllByEmailIgnoreCase(registration.getEmail().trim()).stream()
                        .filter(candidate -> candidate.getRole() == Role.STUDENT)
                        .findFirst().orElse(null);
                if (user != null) {
                    registration.setUser(user);
                    linked++;
                }
            }

            boolean registrationChanged = false;
            if (isPaidActive(registration)
                    && registration.getId() != null
                    && (registration.getRegistrationNumber() == null || registration.getRegistrationNumber().isBlank())) {
                registration.setRegistrationNumber(String.format("%05d", 11110 + registration.getId()));
                registrationNumbersIssued++;
                registrationChanged = true;
            }

            StudentProfile profile = user == null ? null : studentRepository.findByUserId(user.getId()).orElse(null);
            boolean profileChanged = false;
            if (profile != null && (profile.getRegistrationNumber() == null || profile.getRegistrationNumber().isBlank())
                    && registration.getRegistrationNumber() != null && !registration.getRegistrationNumber().isBlank()) {
                profile.setRegistrationNumber(registration.getRegistrationNumber());
                studentRepository.save(profile);
                profilesUpdated++;
                profileChanged = true;
            }

            if (registrationChanged || user != registration.getUser() || profileChanged) {
                registrationRepository.save(registration);
            }
        }

        return Map.of(
                "message", "Student records reconciled without deleting existing data",
                "linked", linked,
                "profilesUpdated", profilesUpdated,
                "registrationNumbersIssued", registrationNumbersIssued
        );
    }

    private StudentSummaryResponse summary(StudentProfile student) {
        User user = student.getUser();
        StudentRegistration registration = user == null ? null : registrationRepository.findByUserId(user.getId()).orElse(null);
        return StudentSummaryResponse.builder()
                .id(student.getId())
                .registrationId(registration == null ? null : registration.getId())
                .fullName(student.getFullName())
                .email(user == null ? null : user.getEmail())
                .phone(student.getPhone())
                .college(student.getCollege())
                .degree(student.getDegree())
                .graduationYear(student.getGraduationYear())
                .skills(student.getSkills())
                .bio(student.getBio())
                .resumeUrl(student.getResumeUrl())
                .applicationCount(applicationRepository.countByStudentId(student.getId()))
                .registrationNumber(registration != null && registration.getRegistrationNumber() != null && !registration.getRegistrationNumber().isBlank()
                        ? registration.getRegistrationNumber() : student.getRegistrationNumber())
                .createdAt(user == null ? null : user.getCreatedAt())
                .build();
    }

    private boolean hasPaidEnrollment(StudentProfile student) {
        User user = student.getUser();
        if (user == null) return true;
        return registrationRepository.findByUserId(user.getId()).map(this::isPaidActive).orElse(true);
    }

    private void requirePaidEnrollment(StudentProfile student) {
        if (!hasPaidEnrollment(student)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Payment is not completed; this student is not registered yet");
        }
    }

    private boolean isPaidActive(StudentRegistration registration) {
        return registration.getPaymentStatus() == PaymentStatus.PAID
                && registration.getStatus() == RegistrationStatus.ACTIVE;
    }
}
