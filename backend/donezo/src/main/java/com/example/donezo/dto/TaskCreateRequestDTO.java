package com.example.donezo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record TaskCreateRequestDTO(
        @NotBlank @Size(min=2, max=255) String title,
        String description,
        UUID assignedToId
) {
    public TaskCreateRequestDTO {
        title = title == null ? null : title.trim();
        description = description == null || description.isBlank() ? null : description.trim();
    }

}
