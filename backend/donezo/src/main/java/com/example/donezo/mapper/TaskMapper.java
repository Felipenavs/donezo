package com.example.donezo.mapper;

import com.example.donezo.dto.TaskCreateResponseDTO;
import com.example.donezo.entity.Task;

public class TaskMapper {

    public static TaskCreateResponseDTO fromEntityToCreateResponseDTO(Task task) {
        return new TaskCreateResponseDTO(
                task.getId(),
                task.getTitle(),
                task.getStatus(),
                task.getCreatedAt(),
                DonezoUserMapper.fromEntityToTaskDTO(task.getCreatedBy()),
                task.getAssignedTo() == null ? null : DonezoUserMapper.fromEntityToTaskDTO(task.getAssignedTo())
                );
    }
}
