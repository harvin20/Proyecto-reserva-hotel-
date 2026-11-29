package com.reservahoteles.dto;

public record TokenResponse(String token, String tokenType, long expiresIn) {}
