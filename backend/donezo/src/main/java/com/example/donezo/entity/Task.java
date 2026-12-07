package com.example.donezo.entity;

import com.example.donezo.entity.enums.TaskStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Generated;

import java.time.Instant;

@Entity
@Getter
@Setter
@Table
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(AccessLevel.NONE)
    private Long id;

    @NotBlank
    private String title;

    private String description;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "place_id")
    private Place place;

    @NotNull
    @Enumerated(EnumType.STRING)
    private TaskStatus status;

    @Generated
    @Setter(AccessLevel.NONE)
    private Instant createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private DonezoUser createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private DonezoUser assignedTo;

    public static Task createTask(String title, String description, Place place, DonezoUser createdBy, DonezoUser assignedTo, TaskStatus taskStatus) {
        Task task = new Task();
        task.title = title;
        task.description = description;
        task.place = place;
        task.createdBy = createdBy;
        task.assignedTo = assignedTo;
        task.status = taskStatus;
        return task;
    }
}
