package com.example.donezo.dto;

import com.example.donezo.entity.enums.TaskStatus;

import java.time.Instant;

public record TaskCreateResponseDTO(
        long id,
        String title,
        TaskStatus status,
        Instant createdAt,
        UserTaskDTO createdBy,
        UserTaskDTO assignedTo
) {
}
