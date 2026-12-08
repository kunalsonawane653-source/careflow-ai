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
import com.careflow.security.FailedLoginTracker;
import com.careflow.security.JwtTokenProvider;
import com.careflow.security.UserImpl;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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

    @Mock
    private FailedLoginTracker failedLoginTracker;

    @Mock
    private HttpServletRequest httpServletRequest;

    @InjectMocks
    private AuthController authController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        when(failedLoginTracker.isLocked(anyString())).thenReturn(false);
        when(failedLoginTracker.getFailedAttempts(anyString())).thenReturn(0);
        when(failedLoginTracker.getRemainingLockoutSeconds(anyString())).thenReturn(0L);
        when(httpServletRequest.getHeader("X-Forwarded-For")).thenReturn(null);
        when(httpServletRequest.getHeader("X-Real-IP")).thenReturn(null);
        when(httpServletRequest.getRemoteAddr()).thenReturn("127.0.0.1");
    }

    @Test
    void signin_returnsTokens_onValidCredentials() {
        var role = Role.builder().name("PATIENT").build();
        var user = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .passwordHash("hashed")
                .firstName("Test")
                .lastName("User")
                .isActive(true)
                .roles(new HashSet<>(Set.of(role)))
                .build();

        var userDetails = new UserImpl(user);
        var auth = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(auth);
        when(tokenProvider.generateToken(any(Authentication.class)))
                .thenReturn("access-token-123");
        when(tokenProvider.generateRefreshToken(any(Authentication.class)))
                .thenReturn("refresh-token-456");
        doNothing().when(failedLoginTracker).recordSuccess(anyString());

        var loginRequest = new LoginRequest("testuser", "password123");
        var response = authController.authenticateUser(loginRequest, httpServletRequest);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        var body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.success()).isTrue();
        var jwtResponse = (JwtResponse) body.data();
        assertThat(jwtResponse.token()).isEqualTo("access-token-123");
        assertThat(jwtResponse.refreshToken()).isEqualTo("refresh-token-456");
        assertThat(jwtResponse.tokenType()).isEqualTo("Bearer");
        verify(failedLoginTracker).recordSuccess("testuser");
    }

    @Test
    void signup_createsUserAndPatientProfile() {
        var signupRequest = new SignupRequest(
                "newuser", "new@example.com", "password123", "John", "Doe", "555-1234"
        );
        var role = Role.builder().name("PATIENT").build();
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
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = authController.registerUser(signupRequest);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        var body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.success()).isTrue();
        verify(patientRepository).save(any(Patient.class));
    }

    @Test
    void signup_returnsError_whenUsernameTaken() {
        var signupRequest = new SignupRequest(
                "existing", "new@example.com", "password123", "John", "Doe", "555-1234"
        );
        when(userRepository.existsByUsername("existing")).thenReturn(true);

        var response = authController.registerUser(signupRequest);

        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
        var body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.success()).isFalse();
        assertThat(body.message()).contains("Username is already taken");
    }

    @Test
    void signup_returnsError_whenEmailTaken() {
        var signupRequest = new SignupRequest(
                "newuser", "existing@example.com", "password123", "John", "Doe", "555-1234"
        );
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        var response = authController.registerUser(signupRequest);

        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
        var body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.success()).isFalse();
        assertThat(body.message()).contains("Email is already in use");
    }

    @Test
    void signin_returns401_onBadCredentials() {
        var loginRequest = new LoginRequest("testuser", "wrongpassword");
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));
        when(failedLoginTracker.isLocked("testuser")).thenReturn(false);
        when(failedLoginTracker.getFailedAttempts("testuser")).thenReturn(1);
        doNothing().when(failedLoginTracker).recordFailure(anyString(), anyString());

        var response = authController.authenticateUser(loginRequest, httpServletRequest);

        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
        var body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.success()).isFalse();
        assertThat(body.message()).contains("Invalid username or password");
        verify(failedLoginTracker).recordFailure("testuser", "127.0.0.1");
    }

    @Test
    void signin_returns423_whenAccountLocked() {
        var loginRequest = new LoginRequest("testuser", "password123");
        when(failedLoginTracker.isLocked("testuser")).thenReturn(true);
        when(failedLoginTracker.getRemainingLockoutSeconds("testuser")).thenReturn(300L);

        var response = authController.authenticateUser(loginRequest, httpServletRequest);

        assertThat(response.getStatusCode().value()).isEqualTo(423);
        var body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.success()).isFalse();
        assertThat(body.message()).contains("Account temporarily locked");
    }

    @Test
    void refreshToken_rotatesRefreshToken() {
        String refreshToken = "old-refresh-token-123";
        when(tokenProvider.validateToken(refreshToken)).thenReturn(true);
        when(tokenProvider.getUsernameFromToken(refreshToken)).thenReturn("testuser");
        when(tokenProvider.isRefreshTokenRevoked(refreshToken)).thenReturn(false);

        var auth = new UsernamePasswordAuthenticationToken("testuser", null, new ArrayList<>());
        when(tokenProvider.generateToken(any(Authentication.class))).thenReturn("new-access-token-456");
        when(tokenProvider.rotateRefreshToken(refreshToken, "testuser")).thenReturn("new-refresh-token-789");

        var response = authController.refreshToken(refreshToken);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        var body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.success()).isTrue();
        var jwtResponse = (JwtResponse) body.data();
        assertThat(jwtResponse.token()).isEqualTo("new-access-token-456");
        assertThat(jwtResponse.refreshToken()).isEqualTo("new-refresh-token-789");
        verify(tokenProvider).rotateRefreshToken(refreshToken, "testuser");
        // rotateRefreshToken internally revokes the old token, no separate call needed
    }

    @Test
    void refreshToken_returns400_onInvalidToken() {
        String refreshToken = "invalid-token";
        when(tokenProvider.validateToken(refreshToken)).thenReturn(false);

        var response = authController.refreshToken(refreshToken);

        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
        var body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.success()).isFalse();
        assertThat(body.message()).contains("Invalid or expired refresh token");
    }

    @Test
    void refreshToken_returns400_onRevokedToken() {
        String refreshToken = "revoked-token";
        when(tokenProvider.validateToken(refreshToken)).thenReturn(true);
        when(tokenProvider.getUsernameFromToken(refreshToken)).thenReturn("testuser");
        when(tokenProvider.isRefreshTokenRevoked(refreshToken)).thenReturn(true);

        var response = authController.refreshToken(refreshToken);

        assertThat(response.getStatusCode().is4xxClientError()).isTrue();
        var body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.success()).isFalse();
        assertThat(body.message()).contains("Refresh token has been revoked");
    }
}
