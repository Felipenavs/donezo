package com.example.donezo.controller;

import com.example.donezo.dto.*;
import com.example.donezo.service.PlaceService;
import com.example.donezo.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/places")
@RequiredArgsConstructor
public class PlaceController {

    private final PlaceService placeService;
    private final TaskService taskService;

    @PostMapping()
    public ResponseEntity<PlaceResponseDTO> createPlace(@RequestBody @Valid PlaceCreateRequestDTO request,
                                                        @AuthenticationPrincipal Jwt jwt) {

        UUID userId = UUID.fromString(jwt.getSubject());
        PlaceResponseDTO res = placeService.createPlace(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @PostMapping("/{placeId}/tasks")
    public ResponseEntity<TaskResponseDTO> createTask(@RequestBody @Valid TaskCreateRequestDTO request,
                                                      @PathVariable("placeId") UUID placeId,
                                                      @AuthenticationPrincipal Jwt jwt) {

        UUID userId = UUID.fromString(jwt.getSubject());
        TaskResponseDTO res = taskService.createTask(request, placeId, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @PutMapping("/{placeId}/tasks/{taskId}/assignee")
    public ResponseEntity<TaskResponseDTO> updateTaskAssignee(@RequestBody @Valid TaskUpdateAssigneeDTO request,
                                                              @PathVariable("placeId") UUID placeId,
                                                              @PathVariable("taskId") Long taskId,
                                                              @AuthenticationPrincipal Jwt jwt)  {

        UUID userId = UUID.fromString(jwt.getSubject());
        TaskResponseDTO res = taskService.updateAssignee(request, placeId, taskId, userId);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }

    @DeleteMapping("/{placeId}/tasks/{taskId}/assignee")
    public ResponseEntity<TaskResponseDTO> unassignTask(@PathVariable("placeId") UUID placeId,
                                                        @PathVariable("taskId") Long taskId,
                                                        @AuthenticationPrincipal Jwt jwt)  {

        UUID userId = UUID.fromString(jwt.getSubject());
        TaskResponseDTO res = taskService.unassignTask(placeId, taskId, userId);
        return ResponseEntity.status(HttpStatus.OK).body(res);
    }
}
