package com.example.donezo.repository;

import com.example.donezo.entity.Task;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, Long> {

    @EntityGraph(attributePaths = {"createdBy", "assignedTo"})
    Optional<Task> findWithCreatedAndAssigneeByIdAndPlaceId(Long taskId, UUID placeId);
}
