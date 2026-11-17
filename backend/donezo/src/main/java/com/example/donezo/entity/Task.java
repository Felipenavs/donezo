package com.example.donezo.entity;

import com.example.donezo.entity.enums.TaskStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Table
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @NotEmpty
    private String title;

    private String description;

    @NotNull
    @NotEmpty
    @Enumerated(EnumType.STRING)
    private TaskStatus status;

    @NotNull
    private LocalDateTime createdAt;
    @NotNull
    private LocalDateTime updatedAt;
    @NotNull
    private LocalDateTime expiresAt;
    @NotNull
    private DonezoUser createdBy;
    private DonezoUser assignedTo;

}
