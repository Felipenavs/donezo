package com.example.donezo.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Locale;

public record LoginRequestDTO(
        @NotBlank String username,
        @NotBlank String password
) {

    public LoginRequestDTO{
        username= username == null ? null : username.trim().toLowerCase(Locale.ROOT);
        password= password == null ? null : password.trim();
    }


}
