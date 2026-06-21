package com.portafolio.enterprise_management_backend.auth;

import com.portafolio.enterprise_management_backend.auth.dto.AuthResponse;
import com.portafolio.enterprise_management_backend.auth.dto.ChangePasswordRequest;
import com.portafolio.enterprise_management_backend.auth.dto.LoginRequest;
import com.portafolio.enterprise_management_backend.auth.service.AuthService;
import com.portafolio.enterprise_management_backend.auth.service.JwtTokenProvider;
import com.portafolio.enterprise_management_backend.auth.service.LoginRateLimiter;
import com.portafolio.enterprise_management_backend.exception.InvalidCredentialsException;
import com.portafolio.enterprise_management_backend.exception.TooManyRequestsException;
import com.portafolio.enterprise_management_backend.exception.UserNotFoundException;
import com.portafolio.enterprise_management_backend.user.model.User;
import com.portafolio.enterprise_management_backend.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String CLIENT_IP = "192.168.1.1";
    private static final String EMAIL = "ana.vargas@empresa.com";

    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private UserRepository userRepository;
    @Mock private LoginRateLimiter rateLimiter;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;


    private User buildUser() {
        User user = new User();
        user.setId(1L);
        user.setEmail(EMAIL);
        user.setPassword("$2a$hashed");
        user.setIsActive(true);
        return user;
    }

    private LoginRequest loginRequest() {
        return new LoginRequest(EMAIL, "password");
    }


    @Nested
    @DisplayName("login")
    class Login {

        @Test
        @DisplayName("returns token when credentials are valid")
        void returnsToken_whenCredentialsValid() {
            when(rateLimiter.isBlocked(CLIENT_IP)).thenReturn(false);
            when(userRepository.findByEmail(any())).thenReturn(Optional.of(buildUser()));
            when(authenticationManager.authenticate(any())).thenReturn(
                    new UsernamePasswordAuthenticationToken(EMAIL, null,
                            List.of(new SimpleGrantedAuthority("MANAGE_EMPLOYEES"))));
            when(jwtTokenProvider.generateToken(any(), any())).thenReturn("jwt-token");
            when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

            AuthResponse result = authService.login(loginRequest(), CLIENT_IP);

            assertThat(result.getToken()).isEqualTo("jwt-token");
            assertThat(result.getType()).isEqualTo("Bearer");
        }

        @Test
        @DisplayName("throws TooManyRequestsException when IP is blocked")
        void throwsTooManyRequests_whenIpBlocked() {
            when(rateLimiter.isBlocked(CLIENT_IP)).thenReturn(true);

            assertThatThrownBy(() -> authService.login(loginRequest(), CLIENT_IP))
                    .isInstanceOf(TooManyRequestsException.class);

            verify(authenticationManager, never()).authenticate(any());
        }

        @Test
        @DisplayName("throws UserNotFoundException when email does not exist")
        void throwsUserNotFound_whenEmailNotFound() {
            when(rateLimiter.isBlocked(CLIENT_IP)).thenReturn(false);
            when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.login(loginRequest(), CLIENT_IP))
                    .isInstanceOf(UserNotFoundException.class);

            verify(authenticationManager, never()).authenticate(any());
        }

        @Test
        @DisplayName("records failed attempt and throws InvalidCredentialsException on wrong password")
        void recordsFailedAttempt_onWrongPassword() {
            when(rateLimiter.isBlocked(CLIENT_IP)).thenReturn(false);
            when(userRepository.findByEmail(any())).thenReturn(Optional.of(buildUser()));
            when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

            assertThatThrownBy(() -> authService.login(loginRequest(), CLIENT_IP))
                    .isInstanceOf(InvalidCredentialsException.class);

            verify(rateLimiter).recordFailedAttempt(CLIENT_IP);
        }

        @Test
        @DisplayName("resets IP attempts on successful login")
        void resetsAttempts_onSuccessfulLogin() {
            when(rateLimiter.isBlocked(CLIENT_IP)).thenReturn(false);
            when(userRepository.findByEmail(any())).thenReturn(Optional.of(buildUser()));
            when(authenticationManager.authenticate(any())).thenReturn(
                    new UsernamePasswordAuthenticationToken(EMAIL, null,
                            List.of(new SimpleGrantedAuthority("MANAGE_EMPLOYEES"))));
            when(jwtTokenProvider.generateToken(any(), any())).thenReturn("jwt-token");
            when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

            authService.login(loginRequest(), CLIENT_IP);

            verify(rateLimiter).resetAttempts(CLIENT_IP);
        }

        @Test
        @DisplayName("does not reset attempts when authentication fails")
        void doesNotResetAttempts_onFailure() {
            when(rateLimiter.isBlocked(CLIENT_IP)).thenReturn(false);
            when(userRepository.findByEmail(any())).thenReturn(Optional.of(buildUser()));
            when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

            assertThatThrownBy(() -> authService.login(loginRequest(), CLIENT_IP))
                    .isInstanceOf(InvalidCredentialsException.class);

            verify(rateLimiter, never()).resetAttempts(any());
        }
    }


    @Nested
    @DisplayName("changePassword")
    class ChangePassword {

        @Test
        @DisplayName("saves hashed new password when current password is correct")
        void savesHashedPassword_whenCurrentPasswordCorrect() {
            User user = buildUser();
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
            when(passwordEncoder.matches("oldPass", "$2a$hashed")).thenReturn(true);
            when(passwordEncoder.encode("newPass")).thenReturn("$2a$newHashed");
            when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            authService.changePassword(new ChangePasswordRequest("oldPass", "newPass"), EMAIL);

            verify(userRepository).save(argThat(u -> "$2a$newHashed".equals(u.getPassword())));
        }

        @Test
        @DisplayName("throws InvalidCredentialsException when current password is wrong")
        void throwsInvalidCredentials_whenCurrentPasswordWrong() {
            User user = buildUser();
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
            when(passwordEncoder.matches("wrongPass", "$2a$hashed")).thenReturn(false);

            assertThatThrownBy(() ->
                    authService.changePassword(new ChangePasswordRequest("wrongPass", "newPass"), EMAIL))
                    .isInstanceOf(InvalidCredentialsException.class);

            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("throws UserNotFoundException when email does not exist")
        void throwsUserNotFound_whenEmailNotFound() {
            when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

            assertThatThrownBy(() ->
                    authService.changePassword(new ChangePasswordRequest("anyPass", "newPass"), EMAIL))
                    .isInstanceOf(UserNotFoundException.class);

            verify(passwordEncoder, never()).matches(any(), any());
            verify(userRepository, never()).save(any());
        }
    }
}
