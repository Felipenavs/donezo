package com.example.donezo.dto;

import com.example.donezo.entity.enums.TaskStatus;
import jakarta.validation.constraints.NotNull;

public record TaskUpdateStatusDTO(
        @NotNull TaskStatus status
        ) {
}
