package com.careflow.controller;

import com.careflow.dto.JwtResponse;
import com.careflow.dto.LoginRequest;
import com.careflow.dto.ApiResponse;
import com.careflow.dto.UserResponse;
import com.careflow.entity.Role;
import com.careflow.entity.User;
import com.careflow.entity.Patient;
import com.careflow.repository.PatientRepository;
import com.careflow.repository.RoleRepository;
import com.careflow.repository.UserRepository;
import com.careflow.security.JwtTokenProvider;
import com.careflow.security.UserImpl;
import com.careflow.security.FailedLoginTracker;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider tokenProvider;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private FailedLoginTracker failedLoginTracker;

    private static final Logger auditLogger = LoggerFactory.getLogger("AUDIT");

    private void auditLog(String event, Map<String, Object> details) {
        var mutableDetails = new java.util.HashMap<>(details);
        mutableDetails.put("timestamp", System.currentTimeMillis());
        mutableDetails.put("event", event);
        LoggerFactory.getLogger("AUDIT").info("AUDIT: {}", mutableDetails);
    }

    @PostMapping("/signin")
    public ResponseEntity<ApiResponse> authenticateUser(@Valid @RequestBody LoginRequest loginRequest, HttpServletRequest request) {
        String username = loginRequest.username();
        String clientIp = getClientIp(request);

        // Check if account is locked
        if (failedLoginTracker.isLocked(username)) {
            long remainingSeconds = failedLoginTracker.getRemainingLockoutSeconds(username);
            auditLog("USER_LOGIN_FAILED", Map.of(
                    "username", username,
                    "reason", "ACCOUNT_LOCKED",
                    "lockoutRemainingSeconds", remainingSeconds
            ));
            return ResponseEntity.status(423) // 423 Locked
                    .body(ApiResponse.error("Account temporarily locked due to multiple failed attempts. Try again in " + remainingSeconds + " seconds."));
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, loginRequest.password()));

            SecurityContextHolder.getContext().setAuthentication(authentication);

            String token = tokenProvider.generateToken(authentication);
            String refreshToken = tokenProvider.generateRefreshToken(authentication);

            UserImpl userDetails = (UserImpl) authentication.getPrincipal();

            // Record successful login - reset failed attempts
            failedLoginTracker.recordSuccess(username);

            auditLog("USER_LOGIN", Map.of("username", username, "userId", userDetails.getId(), "result", "SUCCESS"));

            JwtResponse jwtResponse = new JwtResponse(
                    token,
                    refreshToken,
                    "Bearer",
                    userDetails.getId(),
                    userDetails.getUsername(),
                    userDetails.getEmail(),
                    userDetails.getFirstName(),
                    userDetails.getLastName(),
                    userDetails.getAuthorities().stream()
                            .map(auth -> auth.getAuthority())
                            .toList()
            );

            return ResponseEntity.ok(ApiResponse.success("User authenticated successfully", jwtResponse));

        } catch (BadCredentialsException e) {
            // Record failed login attempt
            failedLoginTracker.recordFailure(username, clientIp);
            int attempts = failedLoginTracker.getFailedAttempts(username);

            auditLog("USER_LOGIN_FAILED", Map.of(
                    "username", username,
                    "reason", "BAD_CREDENTIALS",
                    "failedAttempts", attempts
            ));

            if (failedLoginTracker.isLocked(username)) {
                long remainingSeconds = failedLoginTracker.getRemainingLockoutSeconds(username);
                return ResponseEntity.status(423)
                        .body(ApiResponse.error("Account temporarily locked due to multiple failed attempts. Try again in " + remainingSeconds + " seconds."));
            }

            return ResponseEntity.status(401)
                    .body(ApiResponse.error("Invalid username or password. Attempts remaining: " + (5 - attempts)));
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        return request.getRemoteAddr();
    }

    @PostMapping("/signup")
    public ResponseEntity<ApiResponse> registerUser(@Valid @RequestBody com.careflow.dto.SignupRequest signUpRequest) {
        if (userRepository.existsByUsername(signUpRequest.username())) {
            auditLog("USER_REGISTRATION_FAILED", Map.of("username", signUpRequest.username(), "reason", "USERNAME_EXISTS"));
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Username is already taken!"));
        }

        if (userRepository.existsByEmail(signUpRequest.email())) {
            auditLog("USER_REGISTRATION_FAILED", Map.of("email", signUpRequest.email(), "reason", "EMAIL_EXISTS"));
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Email is already in use!"));
        }

        User user = User.builder()
                .username(signUpRequest.username())
                .email(signUpRequest.email())
                .passwordHash(passwordEncoder.encode(signUpRequest.password()))
                .firstName(signUpRequest.firstName())
                .lastName(signUpRequest.lastName())
                .phone(signUpRequest.phone())
                .isActive(true)
                .build();

        Set<Role> roles = new HashSet<>();
        roleRepository.findByName("PATIENT").ifPresent(roles::add);

        user.setRoles(roles);
        User savedUser = userRepository.save(user);
        patientRepository.save(Patient.builder()
                .user(savedUser)
                .patientNumber("PAT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase())
                .build());

        auditLog("USER_REGISTERED", Map.of("username", signUpRequest.username(), "userId", savedUser.getId()));

        return ResponseEntity.ok(ApiResponse.success("User registered successfully"));
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<ApiResponse> refreshToken(@RequestBody String refreshToken) {
        // Validate the refresh token
        if (!tokenProvider.validateToken(refreshToken)) {
            auditLog("TOKEN_REFRESH_FAILED", Map.of("reason", "INVALID_TOKEN"));
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Invalid or expired refresh token"));
        }

        String username = tokenProvider.getUsernameFromToken(refreshToken);

        // Check if refresh token has been revoked
        if (tokenProvider.isRefreshTokenRevoked(refreshToken)) {
            auditLog("TOKEN_REFRESH_FAILED", Map.of("username", username, "reason", "TOKEN_REVOKED"));
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Refresh token has been revoked"));
        }

        // Create authentication object for token generation
        Authentication authentication = new UsernamePasswordAuthenticationToken(
            username, null, new java.util.ArrayList<>()
        );

        // Generate new access token
        String newAccessToken = tokenProvider.generateToken(authentication);
        String newRefreshToken = tokenProvider.rotateRefreshToken(refreshToken, username);

        auditLog("TOKEN_REFRESHED", Map.of("username", username, "result", "SUCCESS"));

        // Create response
        JwtResponse jwtResponse = new JwtResponse(
                newAccessToken,
                newRefreshToken,
                "Bearer",
                null, // id will be null but not required
                username,
                "", // email not in refresh token
                "", // firstName
                "", // lastName
                new java.util.ArrayList<>() // authorities
        );

        return ResponseEntity.ok(ApiResponse.success("Token refreshed successfully", jwtResponse));
    }

    @PostMapping("/signout")
    public ResponseEntity<ApiResponse> signOut() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null ? auth.getName() : "unknown";
        tokenProvider.revokeAllRefreshTokens(auth);
        SecurityContextHolder.getContext().setAuthentication(null);
        auditLog("USER_LOGOUT", Map.of("username", username, "result", "SUCCESS"));
        return ResponseEntity.ok(ApiResponse.success("User signed out successfully"));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            auditLog("ME_ENDPOINT_ACCESS_FAILED", Map.of("reason", "NOT_AUTHENTICATED"));
            return ResponseEntity.status(401).body(ApiResponse.error("Not authenticated"));
        }

        UserImpl userDetails = (UserImpl) authentication.getPrincipal();
        auditLog("ME_ENDPOINT_ACCESSED", Map.of("userId", userDetails.getId(), "username", userDetails.getUsername()));
        UserResponse userResponse = new UserResponse(
                userDetails.getId(),
                userDetails.getUsername(),
                userDetails.getEmail(),
                userDetails.getFirstName(),
                userDetails.getLastName(),
                userDetails.getAuthorities().stream()
                        .map(auth -> auth.getAuthority())
                        .toList()
        );

        return ResponseEntity.ok(ApiResponse.success("Current user retrieved", userResponse));
    }
}
