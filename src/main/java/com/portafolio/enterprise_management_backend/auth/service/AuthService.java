package com.portafolio.enterprise_management_backend.auth.service;

import com.portafolio.enterprise_management_backend.auth.dto.AuthResponse;
import com.portafolio.enterprise_management_backend.auth.dto.ChangePasswordRequest;
import com.portafolio.enterprise_management_backend.auth.dto.LoginRequest;
import com.portafolio.enterprise_management_backend.exception.InvalidCredentialsException;
import com.portafolio.enterprise_management_backend.exception.TooManyRequestsException;
import com.portafolio.enterprise_management_backend.exception.UserNotFoundException;
import com.portafolio.enterprise_management_backend.user.model.User;
import com.portafolio.enterprise_management_backend.user.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final LoginRateLimiter rateLimiter;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AuthenticationManager authenticationManager,
                       JwtTokenProvider jwtTokenProvider,
                       UserRepository userRepository,
                       LoginRateLimiter rateLimiter,
                       PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.userRepository = userRepository;
        this.rateLimiter = rateLimiter;
        this.passwordEncoder = passwordEncoder;
    }

    public AuthResponse login(LoginRequest loginRequest, String clientIp) {
        if (rateLimiter.isBlocked(clientIp)) {
            log.warn("Blocked login attempt from IP {}", clientIp);
            throw new TooManyRequestsException();
        }

        userRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() -> {
                    log.warn("Login attempt for non-existent email from IP {}", clientIp);
                    return new UserNotFoundException();
                });

        Authentication auth;
        try {
            auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getEmail(),
                            loginRequest.getPassword()
                    )
            );
        } catch (AuthenticationException ex) {
            rateLimiter.recordFailedAttempt(clientIp);
            log.warn("Failed login for email {} from IP {}", loginRequest.getEmail(), clientIp);
            throw new InvalidCredentialsException();
        }

        rateLimiter.resetAttempts(clientIp);
        log.info("Successful login for email {} from IP {}", loginRequest.getEmail(), clientIp);
        String token = jwtTokenProvider.generateToken(loginRequest.getEmail(), auth.getAuthorities());
        return new AuthResponse(token, "Bearer", jwtTokenProvider.getExpirationMs());
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request, String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.warn("Change password attempt for non-existent email {}", email);
                    return new UserNotFoundException();
                });

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            log.warn("Wrong current password on change-password for email {}", email);
            throw new InvalidCredentialsException();
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        log.info("Password changed successfully for email {}", email);
    }
}
