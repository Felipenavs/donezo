package com.example.donezo.service.impl;

import com.example.donezo.dto.TaskCreateRequestDTO;
import com.example.donezo.dto.TaskCreateResponseDTO;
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
    public TaskCreateResponseDTO createTask(TaskCreateRequestDTO request, UUID placeId, UUID userId) {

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
                    .findWithUserAndPlaceByUserIdAndPlaceId(request.assignedToId(), placeId)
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
        return TaskMapper.fromEntityToCreateResponseDTO(task);
    }
}
