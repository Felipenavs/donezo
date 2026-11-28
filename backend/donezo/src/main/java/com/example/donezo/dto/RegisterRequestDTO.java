package com.example.donezo.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public record RegisterRequestDTO(
        @NotBlank @Email @Size(max=254) String email,
        @NotBlank @Size(min=2, max=32)String username,
        @NotBlank @Size(min=8, max =32) String password
) {
    public RegisterRequestDTO{
        email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
        username = username == null ? null : username.trim().toLowerCase(Locale.ROOT);
        password = password == null ? null : password.trim();
    }
}
