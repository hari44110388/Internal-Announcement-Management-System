package com.iams.announcement.service;

import com.iams.announcement.dto.AuthResponse;
import com.iams.announcement.dto.LoginRequest;
import com.iams.announcement.dto.RegisterRequest;
import com.iams.announcement.dto.UserSummaryResponse;
import com.iams.announcement.entity.Role;
import com.iams.announcement.entity.User;
import com.iams.announcement.exception.DuplicateResourceException;
import com.iams.announcement.repository.UserRepository;
import com.iams.announcement.security.JwtService;
import com.iams.announcement.security.UserPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }

        User user = new User(
                request.fullName().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                Role.EMPLOYEE
        );
        User saved = userRepository.save(user);
        UserPrincipal principal = new UserPrincipal(saved);
        String token = jwtService.generateToken(principal);

        return new AuthResponse(token, saved.getId(), saved.getFullName(), saved.getEmail(), saved.getRole());
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        String token = jwtService.generateToken(principal);

        return new AuthResponse(
                token,
                principal.getId(),
                principal.getFullName(),
                principal.getUsername(),
                principal.getRole()
        );
    }

    public UserSummaryResponse getCurrentUser(UserPrincipal principal) {
        return new UserSummaryResponse(
                principal.getId(),
                principal.getFullName(),
                principal.getUsername(),
                principal.getRole()
        );
    }
}
