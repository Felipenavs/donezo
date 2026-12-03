package com.example.donezo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PlaceCreateRequestDTO(
        @NotBlank @Size(min=3, max=255) String name
) {
    public PlaceCreateRequestDTO{
        name = name == null? null : name.trim();
    }
}
