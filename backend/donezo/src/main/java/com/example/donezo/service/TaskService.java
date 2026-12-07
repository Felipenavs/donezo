package com.example.donezo.service;

import com.example.donezo.dto.TaskCreateRequestDTO;
import com.example.donezo.dto.TaskCreateResponseDTO;

import java.util.UUID;

public interface TaskService {
    TaskCreateResponseDTO createTask(TaskCreateRequestDTO request, UUID placeId, UUID userId);
}
