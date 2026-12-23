package com.shriya.backend.service;

import com.shriya.backend.dto.DocumentResponse;
import com.shriya.backend.dto.StudentSummaryResponse;
import com.shriya.backend.entity.StudentProfile;
import com.shriya.backend.entity.StudentRegistration;
import com.shriya.backend.entity.User;
import com.shriya.backend.repository.ApplicationRepository;
import com.shriya.backend.repository.StudentProfileRepository;
import com.shriya.backend.repository.StudentRegistrationRepository;
import com.shriya.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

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
                .map(this::summary)
                .sorted(Comparator.comparing(StudentSummaryResponse::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentSummaryResponse getStudent(Long id) {
        return summary(studentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Student not found")));
    }

    @Transactional
    public void resetPassword(Long studentId, String newPassword) {
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("Password must be at least 8 characters");
        }
        StudentProfile student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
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
        if (registrationRepository.findByUserId(user.getId()).isEmpty()) {
            throw new IllegalArgumentException("This student has no internship enrollment record");
        }
        return documentService.generateAcceptanceForAdmin(user.getId());
    }

    private StudentSummaryResponse summary(StudentProfile student) {
        User user = student.getUser();
        return StudentSummaryResponse.builder()
                .id(student.getId())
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
                .createdAt(user == null ? null : user.getCreatedAt())
                .build();
    }
}
