package com.deskmate.service;

import com.deskmate.dto.AuthResponse;
import com.deskmate.dto.LoginRequest;
import com.deskmate.dto.SignupRequest;
import com.deskmate.dto.UserResponse;
import com.deskmate.entity.Company;
import com.deskmate.entity.Role;
import com.deskmate.entity.User;
import com.deskmate.exception.ConflictException;
import com.deskmate.repository.CompanyRepository;
import com.deskmate.repository.UserRepository;
import com.deskmate.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final HexFormat HEX_FORMAT = HexFormat.of();

    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
        CompanyRepository companyRepository,
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService
    ) {
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        Company company = new Company(request.companyName().trim(), generateUniqueWidgetKey());
        Company savedCompany = companyRepository.save(company);

        String passwordHash = passwordEncoder.encode(request.password());
        User admin = new User(
            savedCompany,
            request.name().trim(),
            normalizedEmail,
            passwordHash,
            Role.ADMIN
        );
        User savedAdmin = userRepository.save(admin);

        String token = jwtService.generateToken(savedAdmin);
        return new AuthResponse(token, jwtService.getExpirationMs(), UserResponse.from(savedAdmin));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        User user = userRepository.findByEmailWithCompany(normalizedEmail)
            .orElseThrow(() -> new BadCredentialsException("Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password.");
        }

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, jwtService.getExpirationMs(), UserResponse.from(user));
    }

    private String generateUniqueWidgetKey() {
        for (int attempt = 0; attempt < 5; attempt++) {
            byte[] bytes = new byte[16];
            SECURE_RANDOM.nextBytes(bytes);
            String candidate = "dm_" + HEX_FORMAT.formatHex(bytes);
            if (!companyRepository.existsByWidgetKey(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate a unique widget key.");
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
