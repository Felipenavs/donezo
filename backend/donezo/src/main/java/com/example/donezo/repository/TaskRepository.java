package com.example.donezo.repository;

import com.example.donezo.entity.Task;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, Long> {

    @EntityGraph(attributePaths = {"createdBy"})
    Optional<Task> findWithCreatorByIdAndPlaceId(Long taskId, UUID placeId);

    @EntityGraph(attributePaths = {"createdBy", "assignedTo"})
    Optional<Task> findWithCreatorAndAssigneeByIdAndPlaceId(Long taskId, UUID placeId);
}
