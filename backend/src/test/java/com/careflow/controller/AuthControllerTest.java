package com.careflow.controller;

import com.careflow.dto.ApiResponse;
import com.careflow.dto.JwtResponse;
import com.careflow.dto.LoginRequest;
import com.careflow.dto.SignupRequest;
import com.careflow.entity.Patient;
import com.careflow.entity.Role;
import com.careflow.entity.User;
import com.careflow.repository.PatientRepository;
import com.careflow.repository.RoleRepository;
import com.careflow.repository.UserRepository;
import com.careflow.security.JwtTokenProvider;
import com.careflow.security.UserDetailsService;
import com.careflow.security.UserImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthControllerTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private UserDetailsService userDetailsService;

    @InjectMocks
    private AuthController authController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void signin_returnsTokens_onValidCredentials() {
        var loginRequest = new LoginRequest("testuser", "password123");
        var user = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .passwordHash("hashed")
                .firstName("Test")
                .lastName("User")
                .build();

        var auth = new UsernamePasswordAuthenticationToken(
                "testuser", "password123", Collections.emptyList()
        );

        var userDetails = new UserImpl(user);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(auth);
        when(tokenProvider.generateToken(any(Authentication.class)))
                .thenReturn("access-token-123");
        when(tokenProvider.generateRefreshToken(any(Authentication.class)))
                .thenReturn("refresh-token-456");

        var response = authController.authenticateUser(loginRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = (ApiResponse) response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.isSuccess()).isTrue();
        var jwtResponse = (JwtResponse) body.getData();
        assertThat(jwtResponse.accessToken()).isEqualTo("access-token-123");
        assertThat(jwtResponse.refreshToken()).isEqualTo("refresh-token-456");
        assertThat(jwtResponse.tokenType()).isEqualTo("Bearer");
    }

    @Test
    void signup_createsUserAndPatientProfile() {
        var signupRequest = new SignupRequest(
                "newuser", "new@example.com", "password123", "John", "Doe", "555-1234"
        );
        var role = new Role("PATIENT");
        var savedUser = User.builder()
                .id(1L)
                .username("newuser")
                .email("new@example.com")
                .passwordHash("hashed")
                .firstName("John")
                .lastName("Doe")
                .build();

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(roleRepository.findByName("PATIENT")).thenReturn(Optional.of(role));
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        var response = authController.registerUser(signupRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = (ApiResponse) response.getBody();
        assertThat(body.isSuccess()).isTrue();
        verify(patientRepository).save(any(Patient.class));
    }

    @Test
    void signup_returnsError_whenUsernameTaken() {
        var signupRequest = new SignupRequest(
                "existing", "new@example.com", "password123", "John", "Doe", "555-1234"
        );
        when(userRepository.existsByUsername("existing")).thenReturn(true);

        var response = authController.registerUser(signupRequest);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        var body = (ApiResponse) response.getBody();
        assertThat(body.isSuccess()).isFalse();
        assertThat(body.getMessage()).contains("Username is already taken");
    }

    @Test
    void refreshToken_returnsNewTokens_whenValid() {
        var oldRefreshToken = "old-refresh-token";
        when(tokenProvider.validateToken(oldRefreshToken)).thenReturn(true);
        when(tokenProvider.isRefreshTokenRevoked(oldRefreshToken)).thenReturn(false);
        when(tokenProvider.getUsernameFromToken(oldRefreshToken)).thenReturn("testuser");
        when(tokenProvider.generateToken(any(Authentication.class))).thenReturn("new-access-token");
        when(tokenProvider.rotateRefreshToken(oldRefreshToken, "testuser")).thenReturn("new-refresh-token");

        var response = authController.refreshToken(oldRefreshToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = (ApiResponse) response.getBody();
        assertThat(body.isSuccess()).isTrue();
        var jwtResponse = (JwtResponse) body.getData();
        assertThat(jwtResponse.accessToken()).isEqualTo("new-access-token");
        assertThat(jwtResponse.refreshToken()).isEqualTo("new-refresh-token");
        verify(tokenProvider).revokeRefreshToken(oldRefreshToken);
    }

    @Test
    void refreshToken_returnsError_whenTokenInvalid() {
        var invalidToken = "invalid-token";
        when(tokenProvider.validateToken(invalidToken)).thenReturn(false);

        var response = authController.refreshToken(invalidToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        var body = (ApiResponse) response.getBody();
        assertThat(body.isSuccess()).isFalse();
        assertThat(body.getMessage()).contains("Invalid or expired refresh token");
    }

    @Test
    void refreshToken_returnsError_whenTokenRevoked() {
        var revokedToken = "revoked-token";
        when(tokenProvider.validateToken(revokedToken)).thenReturn(true);
        when(tokenProvider.isRefreshTokenRevoked(revokedToken)).thenReturn(true);

        var response = authController.refreshToken(revokedToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        var body = (ApiResponse) response.getBody();
        assertThat(body.isSuccess()).isFalse();
        assertThat(body.getMessage()).contains("Refresh token has been revoked");
    }

    @Test
    void signOut_revokesAllTokens_andClearsAuth() {
        var auth = mock(Authentication.class);

        var response = authController.signOut();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        var body = (ApiResponse) response.getBody();
        assertThat(body.isSuccess()).isTrue();
        verify(tokenProvider).revokeAllRefreshTokens(auth);
    }
}
