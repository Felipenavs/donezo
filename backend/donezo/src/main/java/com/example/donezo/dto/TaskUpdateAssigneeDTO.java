package com.example.donezo.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record TaskUpdateAssigneeDTO(
        @NotNull UUID assignedToId
) {
}
