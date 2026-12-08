package com.company.accessauditor.security.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {

    public static final String BEARER = "Bearer";

    @Override
    public String toString() {
        return "TokenResponse[tokenType=" + tokenType + ", expiresIn=" + expiresIn + "]";
    }
}
