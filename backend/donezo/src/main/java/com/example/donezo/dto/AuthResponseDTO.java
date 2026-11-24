package com.example.donezo.dto;


public record AuthResponseDTO(
        String accessToken,
        String tokenType,
        long expiresIn
) {
}
