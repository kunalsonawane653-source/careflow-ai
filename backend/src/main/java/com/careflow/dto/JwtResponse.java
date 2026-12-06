package com.careflow.dto;

import java.util.List;

public record JwtResponse(
    String token,
    String refreshToken,
    String tokenType,
    Long id,
    String username,
    String email,
    String firstName,
    String lastName,
    List<String> roles
) {}