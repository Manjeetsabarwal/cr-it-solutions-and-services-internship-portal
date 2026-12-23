package com.shriya.backend.service;

import com.shriya.backend.dto.AuthResponse;
import com.shriya.backend.dto.LoginRequest;
import com.shriya.backend.dto.RegisterRequest;
import com.shriya.backend.dto.StudentPasswordResetRequest;
import com.shriya.backend.entity.User;
import com.shriya.backend.enums.Role;
import com.shriya.backend.repository.UserRepository;
import com.shriya.backend.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import com.shriya.backend.entity.StudentProfile;
import com.shriya.backend.entity.StudentRegistration;
import com.shriya.backend.repository.StudentProfileRepository;
import com.shriya.backend.repository.StudentRegistrationRepository;
import com.shriya.backend.enums.RegistrationStatus;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;

    private final BCryptPasswordEncoder passwordEncoder;

    private final JwtService jwtService;

    private final EmailService emailService;

    private final StudentProfileRepository studentProfileRepository;
    private final StudentRegistrationRepository registrationRepository;

    public String register(RegisterRequest request) {

            System.out.println("Email received: " + request.getEmail());

    boolean exists = userRepository.existsByEmail(request.getEmail());

        System.out.println("Email exists: " + exists);

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.STUDENT)
                .createdAt(LocalDateTime.now())
                .build();

        User savedUser = userRepository.save(user);

StudentProfile profile = StudentProfile.builder()
        .user(savedUser)
        .fullName(savedUser.getFullName())
        .phone("")
        .college("")
        .degree("")
        .graduationYear(null)
        .skills("")
        .resumeUrl("")
        .bio("")
        .build();

studentProfileRepository.save(profile);

        try {
            emailService.sendWelcomeEmail(
                    user.getFullName(),
                    user.getEmail()
            );
        } catch (Exception e) {
            e.printStackTrace();
        }

        return "Student registered successfully";
    }

    public AuthResponse login(LoginRequest request) {
    String identifier = request.getEmail() == null ? "" : request.getEmail().trim();
    Optional<StudentRegistration> registration = identifier.contains("@")
            ? registrationRepository.findByEmailIgnoreCase(identifier)
            : findRegistrationByPhone(identifier);
    User user = registration.flatMap(item -> Optional.ofNullable(item.getUser()))
            .orElseGet(() -> identifier.contains("@")
                    ? userRepository.findByEmailIgnoreCase(identifier).orElse(null)
                    : findUserByPhone(identifier));
    if (user == null) throw new RuntimeException("Invalid email/phone or password");

    registrationRepository.findByUserId(user.getId()).ifPresent(userRegistration -> {
        if (userRegistration.getStatus() == RegistrationStatus.EXPIRED) {
            throw new RuntimeException("This internship account expired after the 3-month verification window");
        }
    });

    if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
        if (registration.isEmpty() || registration.get().getPasswordHash() == null
                || !passwordEncoder.matches(request.getPassword(), registration.get().getPasswordHash())) {
            throw new RuntimeException("Invalid email or password");
        }
        user.setPassword(registration.get().getPasswordHash());
        userRepository.save(user);
    }

    String token = jwtService.generateToken(user.getEmail());

    return new AuthResponse(token, "Login successful", user.getId(), user.getFullName(), user.getRole().name());
}

    private Optional<StudentRegistration> findRegistrationByPhone(String phone) {
        Optional<StudentRegistration> exact = registrationRepository.findByPhone(phone);
        if (exact.isPresent()) return exact;
        String normalized = normalizePhone(phone);
        return registrationRepository.findAll().stream()
                .filter(item -> normalized.equals(normalizePhone(item.getPhone())))
                .findFirst();
    }

    private User findUserByPhone(String phone) {
        String normalized = normalizePhone(phone);
        return userRepository.findAll().stream()
                .filter(item -> item.getStudentProfile() != null
                        && normalized.equals(normalizePhone(item.getStudentProfile().getPhone())))
                .findFirst().orElse(null);
    }

    private String normalizePhone(String phone) {
        if (phone == null) return "";
        String digits = phone.replaceAll("\\D", "");
        return digits.length() > 10 ? digits.substring(digits.length() - 10) : digits;
    }

    public String resetStudentPassword(StudentPasswordResetRequest request) {
        String email = normalize(request.getEmail());
        String phone = normalize(request.getPhone());
        String roll = normalize(request.getRollNumber());
        String universityRoll = normalize(request.getUniversityRollNumber());
        String newPassword = request.getNewPassword() == null ? "" : request.getNewPassword().trim();

        if (newPassword.length() < 8) throw new IllegalArgumentException("New password must be at least 8 characters");
        if (email.isBlank() && phone.isBlank()) throw new IllegalArgumentException("Enter your email or phone number");
        boolean hasRoll = !roll.isBlank() || !universityRoll.isBlank();
        if (phone.isBlank() && email.isBlank()) throw new IllegalArgumentException("Enter your email or phone number");
        if (phone.isBlank() && !hasRoll) throw new IllegalArgumentException("Enter phone number or a college/university roll number");

        StudentRegistration registration = registrationRepository.findAll().stream()
                .filter(r -> matchesResetIdentity(r, email, phone, roll, universityRoll))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("The provided details do not match any student account"));
        if (registration.getUser() == null) throw new IllegalArgumentException("This student account is not active yet");

        String encoded = passwordEncoder.encode(newPassword);
        registration.setPasswordHash(encoded);
        registration.setUpdatedAt(LocalDateTime.now());
        registrationRepository.save(registration);
        User user = registration.getUser();
        user.setPassword(encoded);
        userRepository.save(user);
        return "Password reset successfully. You can now sign in.";
    }

    private boolean matchesResetIdentity(StudentRegistration registration, String email, String phone, String roll, String universityRoll) {
        boolean emailMatches = !email.isBlank() && email.equals(normalize(registration.getEmail()));
        boolean phoneMatches = !phone.isBlank() && phone.equals(normalize(registration.getPhone()));
        boolean rollMatches = !roll.isBlank() && roll.equals(normalize(registration.getRollNumber()));
        boolean universityRollMatches = !universityRoll.isBlank() && universityRoll.equals(normalize(registration.getUniversityRollNumber()));
        boolean primaryMatches = emailMatches || phoneMatches;
        boolean secondFactorMatches = rollMatches || universityRollMatches;
        return (emailMatches && phoneMatches) || (primaryMatches && secondFactorMatches);
    }

    private String normalize(String value) { return value == null ? "" : value.trim().toLowerCase(Locale.ROOT); }
}
