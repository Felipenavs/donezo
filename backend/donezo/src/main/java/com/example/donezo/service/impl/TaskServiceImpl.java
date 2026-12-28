package com.example.donezo.service.impl;

import com.example.donezo.dto.TaskCreateRequestDTO;
import com.example.donezo.dto.TaskResponseDTO;
import com.example.donezo.dto.TaskUpdateAssigneeDTO;
import com.example.donezo.dto.TaskUpdateStatusDTO;
import com.example.donezo.entity.DonezoUser;
import com.example.donezo.entity.Membership;
import com.example.donezo.entity.Task;
import com.example.donezo.entity.enums.MembershipRole;
import com.example.donezo.entity.enums.TaskStatus;
import com.example.donezo.exception.DonezoException;
import com.example.donezo.exception.enums.DonezoError;
import com.example.donezo.mapper.TaskMapper;
import com.example.donezo.repository.MembershipRepository;
import com.example.donezo.repository.TaskRepository;
import com.example.donezo.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final MembershipRepository membershipRepository;

    @Override
    @Transactional
    public TaskResponseDTO createTask(TaskCreateRequestDTO request, UUID placeId, UUID userId) {

        //check the requesting user is a member of the place
        Membership adminMembership = membershipRepository
                .findWithUserAndPlaceByUserIdAndPlaceId(userId, placeId)
                .orElseThrow(() -> new DonezoException(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION));

        //check the requesting user is an Admin of the place
        if(adminMembership.getRole() != MembershipRole.ADMIN){
            throw new DonezoException(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION);
        }

        // if the request has an assigned user
        DonezoUser assignedTo = null;
        if(request.assignedToId() != null){

            //check the assigned user is a member of the place
            Membership assignedToMembership = membershipRepository
                    .findWithUserByUserIdAndPlaceId(request.assignedToId(), placeId)
                    .orElseThrow(() -> new DonezoException(DonezoError.MEMBERSHIP_ASSIGNEE_NOT_A_MEMBER));

            assignedTo = assignedToMembership.getUser();
        }

        //create task
        Task task = Task.createTask(
                request.title(),
                request.description(),
                adminMembership.getPlace(),
                adminMembership.getUser(),
                assignedTo,
                TaskStatus.TODO
        );

        task = taskRepository.save(task);
        return TaskMapper.fromEntityToResponseDTO(task);
    }

    @Override
    @Transactional
    public TaskResponseDTO updateAssignee(TaskUpdateAssigneeDTO request, UUID placeId, Long taskId, UUID userId) {

        //check the requesting user is a member of the place
        Membership adminMembership = membershipRepository
                .findByUserIdAndPlaceId(userId, placeId)
                .orElseThrow(() -> new DonezoException(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION));

        //check the requesting user is an Admin of the place
        if(adminMembership.getRole() != MembershipRole.ADMIN){
            throw new DonezoException(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION);
        }

        Task task = taskRepository.findWithCreatorByIdAndPlaceId(taskId, placeId)
                .orElseThrow(()-> new DonezoException(DonezoError.TASK_NOT_FOUND));

        //check task is not completed
        if(task.getStatus() == TaskStatus.COMPLETED){
            throw new DonezoException(DonezoError.TASK_ALREADY_COMPLETED);
        }

        //check the assigned user is a member of the place
        Membership assignedToMembership = membershipRepository
                .findWithUserByUserIdAndPlaceId(request.assignedToId(), placeId)
                .orElseThrow(() -> new DonezoException(DonezoError.MEMBERSHIP_ASSIGNEE_NOT_A_MEMBER));

        task.setAssignedTo(assignedToMembership.getUser());
        return TaskMapper.fromEntityToResponseDTO(task);
    }

    @Override
    @Transactional
    public TaskResponseDTO unassignTask(UUID placeId, Long taskId, UUID userId) {

        //check the requesting user is a member of the place
        Membership adminMembership = membershipRepository
                .findByUserIdAndPlaceId(userId, placeId)
                .orElseThrow(() -> new DonezoException(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION));

        //check the requesting user is an Admin of the place
        if(adminMembership.getRole() != MembershipRole.ADMIN){
            throw new DonezoException(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION);
        }

        Task task = taskRepository.findWithCreatorByIdAndPlaceId(taskId, placeId)
                .orElseThrow(()-> new DonezoException(DonezoError.TASK_NOT_FOUND));

        //check task is not completed
        if(task.getStatus() == TaskStatus.COMPLETED){
            throw new DonezoException(DonezoError.TASK_ALREADY_COMPLETED);
        }

        task.setAssignedTo(null);
        return TaskMapper.fromEntityToResponseDTO(task);
    }

    @Override
    @Transactional
    public TaskResponseDTO updateStatus(TaskUpdateStatusDTO request, UUID placeId, Long taskId, UUID userId) {

        Membership userMembership = membershipRepository.findByUserIdAndPlaceId(userId, placeId)
                .orElseThrow(()-> new DonezoException(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION));

        Task task = taskRepository.findWithCreatorAndAssigneeByIdAndPlaceId(taskId, placeId)
                .orElseThrow(()-> new DonezoException(DonezoError.TASK_NOT_FOUND));

        boolean isAdmin = userMembership.getRole() == MembershipRole.ADMIN;
        boolean isAssignee = task.getAssignedTo() != null && task.getAssignedTo().getId().equals(userId);

        if(!isAdmin && !isAssignee){
            throw new DonezoException(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION);
        }

        task.setStatus(request.status());
        return TaskMapper.fromEntityToResponseDTO(task);
    }
}
