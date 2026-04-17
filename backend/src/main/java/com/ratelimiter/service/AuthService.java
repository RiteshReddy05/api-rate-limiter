package com.ratelimiter.service;

import com.ratelimiter.dto.AuthDto;
import com.ratelimiter.entity.AdminUser;
import com.ratelimiter.exception.DuplicateResourceException;
import com.ratelimiter.repository.AdminUserRepository;
import com.ratelimiter.security.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    public AuthDto.LoginResponse login(AuthDto.LoginRequest request) {
        AdminUser user = adminUserRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (!user.getIsActive()) {
            throw new BadCredentialsException("Account is disabled");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }

        String token = jwtUtils.generateToken(user.getUsername(), user.getRole().name());

        return AuthDto.LoginResponse.builder()
                .token(token)
                .username(user.getUsername())
                .role(user.getRole().name())
                .expiresIn(86400000)
                .build();
    }

    public AdminUser register(AuthDto.RegisterRequest request) {
        if (adminUserRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateResourceException("Username already exists");
        }
        if (adminUserRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already exists");
        }

        AdminUser user = AdminUser.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole() != null ?
                        AdminUser.Role.valueOf(request.getRole()) : AdminUser.Role.ADMIN)
                .isActive(true)
                .build();

        return adminUserRepository.save(user);
    }
}
