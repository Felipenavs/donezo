package com.example.donezo.dto;

import com.example.donezo.entity.enums.TaskStatus;

import java.time.Instant;

public record TaskResponseDTO(
        long id,
        String title,
        String description,
        TaskStatus status,
        Instant createdAt,
        UserTaskDTO createdBy,
        UserTaskDTO assignedTo
) {
}