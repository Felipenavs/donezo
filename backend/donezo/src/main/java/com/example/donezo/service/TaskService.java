package com.example.donezo.service;

import com.example.donezo.dto.TaskCreateRequestDTO;
import com.example.donezo.dto.TaskResponseDTO;
import com.example.donezo.dto.TaskUpdateAssigneeDTO;
import com.example.donezo.dto.TaskUpdateStatusDTO;

import java.util.UUID;

public interface TaskService {

    TaskResponseDTO createTask(TaskCreateRequestDTO request, UUID placeId, UUID userId);
    TaskResponseDTO updateAssignee(TaskUpdateAssigneeDTO request, UUID placeId, Long taskId, UUID userId);
    TaskResponseDTO unassignTask(UUID placeId, Long taskId, UUID userId);

    TaskResponseDTO updateStatus(TaskUpdateStatusDTO request, UUID placeId, Long taskId, UUID userId);
}
