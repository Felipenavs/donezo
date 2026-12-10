package com.example.donezo.mapper;

import com.example.donezo.dto.TaskResponseDTO;
import com.example.donezo.entity.Task;

public class TaskMapper {

    public static TaskResponseDTO fromEntityToResponseDTO(Task task) {
        return new TaskResponseDTO(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getStatus(),
                task.getCreatedAt(),
                DonezoUserMapper.fromEntityToTaskDTO(task.getCreatedBy()),
                task.getAssignedTo() == null ? null : DonezoUserMapper.fromEntityToTaskDTO(task.getAssignedTo())
        );
    }
}
