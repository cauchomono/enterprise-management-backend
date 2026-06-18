package com.portafolio.enterprise_management_backend.auth.service;

import com.portafolio.enterprise_management_backend.auth.dto.AuthResponse;
import com.portafolio.enterprise_management_backend.auth.dto.LoginRequest;
import com.portafolio.enterprise_management_backend.user.model.User;
import com.portafolio.enterprise_management_backend.user.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;

    public AuthService(AuthenticationManager authenticationManager, 
                       JwtTokenProvider jwtTokenProvider, 
                       UserRepository userRepository) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.userRepository = userRepository;
    }

    public AuthResponse login(LoginRequest loginRequest) {
        User user = userRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!user.getIsActive()) {
            throw new RuntimeException("User account is inactive");
        }

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getEmail(),
                        loginRequest.getPassword()
                )
        );

        String token = jwtTokenProvider.generateToken(loginRequest.getEmail());
        long expirationMs = 86400000L;

        return new AuthResponse(token, "Bearer", expirationMs);
    }
}
