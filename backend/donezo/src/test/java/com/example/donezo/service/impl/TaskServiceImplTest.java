package com.example.donezo.service.impl;

import com.example.donezo.dto.TaskCreateRequestDTO;
import com.example.donezo.dto.TaskResponseDTO;
import com.example.donezo.dto.TaskUpdateAssigneeDTO;
import com.example.donezo.dto.TaskUpdateStatusDTO;
import com.example.donezo.entity.DonezoUser;
import com.example.donezo.entity.Membership;
import com.example.donezo.entity.Place;
import com.example.donezo.entity.Task;
import com.example.donezo.entity.enums.MembershipRole;
import com.example.donezo.entity.enums.TaskStatus;
import com.example.donezo.exception.DonezoException;
import com.example.donezo.exception.enums.DonezoError;
import com.example.donezo.repository.MembershipRepository;
import com.example.donezo.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TaskServiceImplTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private MembershipRepository membershipRepository;

    @InjectMocks
    private TaskServiceImpl taskService;


    private static final UUID PLACE_ID = UUID.fromString("31111111-1111-1111-1111-111111111111");
    private static final UUID ADMIN_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MEMBER_ID = UUID.fromString("21111111-1111-1111-1111-111111111111");
    private static final UUID MEMBER_2_ID = UUID.fromString("91111111-1111-1111-1111-111111111111");

    private static final String ADMIN_USERNAME = "admin-username";
    private static final String MEMBER_USERNAME = "member-username";


    private static final long TASK_ID = 3;
    private static final String TASK_TITLE = "Limpiar cocina";
    private static final String TASK_DESCRIPTION = "Limpiar cocina y las ollas tambien";
    private static final TaskStatus TASK_STATUS = TaskStatus.TODO;

    DonezoUser member2;
    Membership adminMembership;
    Membership memberMembership;
    Membership member2Membership;
    Place place;
    Task task;
    TaskCreateRequestDTO request;
    TaskCreateRequestDTO requestWithoutAssignee;
    TaskUpdateAssigneeDTO taskUpdateAssignee;


    @BeforeEach
    void setUp() {

        DonezoUser adminUser = new DonezoUser();
        adminUser.setUsername(ADMIN_USERNAME);
        ReflectionTestUtils.setField(adminUser, "id", ADMIN_ID);

        DonezoUser memberUser = new DonezoUser();
        memberUser.setUsername(MEMBER_USERNAME);
        ReflectionTestUtils.setField(memberUser, "id", MEMBER_ID);

        member2 = new DonezoUser();
        ReflectionTestUtils.setField(member2, "id", MEMBER_2_ID);
        member2.setUsername("member2-username");
        member2.setEmail("member2-email");

        place = new Place();
        ReflectionTestUtils.setField(place, "id", PLACE_ID);

        adminMembership = new Membership();
        adminMembership.setRole(MembershipRole.ADMIN);
        adminMembership.setUser(adminUser);
        adminMembership.setPlace(place);

        memberMembership = new Membership();
        memberMembership.setRole(MembershipRole.MEMBER);
        memberMembership.setUser(memberUser);
        memberMembership.setPlace(place);

        member2Membership = new Membership();
        member2Membership.setRole(MembershipRole.MEMBER);
        member2Membership.setUser(member2);
        member2Membership.setPlace(place);

        request = new TaskCreateRequestDTO(TASK_TITLE, TASK_DESCRIPTION, MEMBER_ID);
        requestWithoutAssignee = new TaskCreateRequestDTO(TASK_TITLE, TASK_DESCRIPTION, null);

        task = new Task();
        ReflectionTestUtils.setField(task, "id", TASK_ID);
        task.setTitle(TASK_TITLE);
        task.setDescription(TASK_DESCRIPTION);
        task.setStatus(TASK_STATUS);
        task.setPlace(place);
        task.setCreatedBy(adminUser);
        task.setAssignedTo(memberUser);

        taskUpdateAssignee = new TaskUpdateAssigneeDTO(MEMBER_2_ID);

    }


    @Test
    @DisplayName("createTask: admin with a member as assignee -> saves a TODO task created by the admin and assigned to the member, and returns it")
    void createTask_whenValidAdminWithAssignee_savesTask(){

        //given
        Instant now = Instant.now();
        when(membershipRepository.findWithUserAndPlaceByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));

        when(membershipRepository.findWithUserByUserIdAndPlaceId(MEMBER_ID, PLACE_ID))
                .thenReturn(Optional.of(memberMembership));
        when(taskRepository.save(any(Task.class))).thenAnswer(i -> {
            Task task = i.getArgument(0);
            ReflectionTestUtils.setField(task, "id", TASK_ID);
            ReflectionTestUtils.setField(task, "createdAt", now);
            return task;
        });

        //when
        var res = taskService.createTask(request, PLACE_ID, ADMIN_ID);

        //then
        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(captor.capture());
        Task task = captor.getValue();

        //then: check saved task
        assertThat(task.getId()).isEqualTo(TASK_ID);
        assertThat(task.getTitle()).isEqualTo(TASK_TITLE);
        assertThat(task.getDescription()).isEqualTo(TASK_DESCRIPTION);
        assertThat(task.getStatus()).isEqualTo(TASK_STATUS);
        assertThat(task.getCreatedAt()).isEqualTo(now);
        assertThat(task.getPlace()).isSameAs(place);
        assertThat(task.getCreatedBy()).isSameAs(adminMembership.getUser());
        assertThat(task.getAssignedTo()).isSameAs(memberMembership.getUser());
        //then: check returned task dto
        assertThat(res.id()).isEqualTo(TASK_ID);
        assertThat(res.title()).isEqualTo(TASK_TITLE);
        assertThat(res.status()).isEqualTo(TASK_STATUS);
        assertThat(res.createdAt()).isEqualTo(now);
        assertThat(res.createdBy().id()).isEqualTo(ADMIN_ID.toString());
        assertThat(res.createdBy().username()).isEqualTo(ADMIN_USERNAME);
        assertThat(res.assignedTo().id()).isEqualTo(MEMBER_ID.toString());
        assertThat(res.assignedTo().username()).isEqualTo(MEMBER_USERNAME);

        verify(membershipRepository).findWithUserAndPlaceByUserIdAndPlaceId(ADMIN_ID, PLACE_ID);
        verify(membershipRepository).findWithUserByUserIdAndPlaceId(MEMBER_ID, PLACE_ID);
    }

    @Test
    @DisplayName("createTask: admin without assignee -> saves an unassigned TODO task and only looks up the admin's membership")
    void createTask_whenValidAdminWithoutAssignee_savesTask(){

        Instant now = Instant.now();
        when(membershipRepository.findWithUserAndPlaceByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));

        when(taskRepository.save(any(Task.class))).thenAnswer(i -> {
            Task task = i.getArgument(0);
            ReflectionTestUtils.setField(task, "id", TASK_ID);
            ReflectionTestUtils.setField(task, "createdAt", now);
            return task;
        });

        //when
        var res = taskService.createTask(requestWithoutAssignee, PLACE_ID, ADMIN_ID);

        //then
        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(captor.capture());
        Task task = captor.getValue();

        //then: check saved task
        assertThat(task.getId()).isEqualTo(TASK_ID);
        assertThat(task.getTitle()).isEqualTo(TASK_TITLE);
        assertThat(task.getDescription()).isEqualTo(TASK_DESCRIPTION);
        assertThat(task.getStatus()).isEqualTo(TASK_STATUS);
        assertThat(task.getCreatedAt()).isEqualTo(now);
        assertThat(task.getPlace()).isSameAs(place);
        assertThat(task.getCreatedBy()).isSameAs(adminMembership.getUser());
        assertThat(task.getAssignedTo()).isNull();
        //then: check returned task dto
        assertThat(res.id()).isEqualTo(TASK_ID);
        assertThat(res.title()).isEqualTo(TASK_TITLE);
        assertThat(res.status()).isEqualTo(TASK_STATUS);
        assertThat(res.createdAt()).isEqualTo(now);
        assertThat(res.createdBy().id()).isEqualTo(ADMIN_ID.toString());
        assertThat(res.createdBy().username()).isEqualTo(ADMIN_USERNAME);
        assertThat(res.assignedTo()).isNull();

        verify(membershipRepository).findWithUserAndPlaceByUserIdAndPlaceId(ADMIN_ID, PLACE_ID);
        verifyNoMoreInteractions(membershipRepository);
    }

    @Test
    @DisplayName("createTask: requesting user not a member (or place does not exist) -> MEMBERSHIP_FORBIDDEN_ACTION and nothing saved")
    void createTask_whenRequestingUserNotMember_throwsForbiddenAction(){

        when(membershipRepository.findWithUserAndPlaceByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.empty());

        var ex = assertThrows(DonezoException.class,
                () -> taskService.createTask(request, PLACE_ID, ADMIN_ID ));

        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION);
        verify(taskRepository, never()).save(any(Task.class));
        verify(membershipRepository).findWithUserAndPlaceByUserIdAndPlaceId(ADMIN_ID, PLACE_ID);
        verifyNoMoreInteractions(membershipRepository);
    }

    @Test
    @DisplayName("createTask: requesting user is a MEMBER, not an ADMIN -> MEMBERSHIP_FORBIDDEN_ACTION, no assignee lookup and nothing saved")
    void createTask_whenRequestingUserNotAdmin_throwsForbiddenAction(){

        when(membershipRepository.findWithUserAndPlaceByUserIdAndPlaceId(MEMBER_ID, PLACE_ID))
                .thenReturn(Optional.of(memberMembership));

        var ex = assertThrows(DonezoException.class,
                () -> taskService.createTask(request, PLACE_ID, MEMBER_ID));

        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION);
        verify(taskRepository, never()).save(any(Task.class));
        verify(membershipRepository).findWithUserAndPlaceByUserIdAndPlaceId(MEMBER_ID, PLACE_ID);
        verifyNoMoreInteractions(membershipRepository);
    }

    @Test
    @DisplayName("createTask: assignee not a member of the place -> MEMBERSHIP_ASSIGNEE_NOT_A_MEMBER and nothing saved")
    void createTask_whenAssigneeNotAMember_throwsAssigneeNotMember(){

        when(membershipRepository.findWithUserAndPlaceByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));

        when(membershipRepository.findWithUserByUserIdAndPlaceId(MEMBER_ID, PLACE_ID))
                .thenReturn(Optional.empty());

        var ex = assertThrows(DonezoException.class,
                () -> taskService.createTask(request, PLACE_ID, ADMIN_ID));

        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_ASSIGNEE_NOT_A_MEMBER);
        verify(taskRepository, never()).save(any(Task.class));
        verify(membershipRepository).findWithUserAndPlaceByUserIdAndPlaceId(ADMIN_ID, PLACE_ID);
        verify(membershipRepository).findWithUserByUserIdAndPlaceId(MEMBER_ID, PLACE_ID);
        verifyNoMoreInteractions(membershipRepository);
    }

    @Test
    @DisplayName("updateAssignee: admin reassigns the task to another member -> the task and the response show the new assignee")
    void updateAssignee_whenSuccess_updatesTaskAssignee() {

        //given
        when(membershipRepository.findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));

        when(taskRepository.findWithCreatorByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.of(task));

        when(membershipRepository.findWithUserByUserIdAndPlaceId(MEMBER_2_ID, PLACE_ID))
                .thenReturn(Optional.of(member2Membership));

        //when
        var res = taskService.updateAssignee(taskUpdateAssignee, PLACE_ID, TASK_ID,  ADMIN_ID);

        //then
        assertThat(task.getAssignedTo()).isSameAs(member2);
        assertThat(task.getCreatedBy()).isSameAs(adminMembership.getUser());
        assertThat(res.id()).isEqualTo(TASK_ID);
        assertThat(res.title()).isEqualTo(TASK_TITLE);
        assertThat(res.description()).isEqualTo(TASK_DESCRIPTION);
        assertThat(res.status()).isEqualTo(TASK_STATUS);
        assertThat(res.createdBy().id()).isEqualTo(ADMIN_ID.toString());
        assertThat(res.createdBy().username()).isEqualTo(ADMIN_USERNAME);
        assertThat(res.assignedTo().id()).isEqualTo(MEMBER_2_ID.toString());
        assertThat(res.assignedTo().username()).isEqualTo(member2.getUsername());
    }

    @Test
    @DisplayName("updateAssignee: requesting user not a member (or place does not exist) -> MEMBERSHIP_FORBIDDEN_ACTION and the task is never loaded")
    void updateAssignee_whenRequestingUserNotMember_throwsForbiddenAction() {

        //given
        when(membershipRepository.findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.empty());

        //when
        var ex = assertThrows(DonezoException.class,
                () -> taskService.updateAssignee(taskUpdateAssignee, PLACE_ID, TASK_ID, ADMIN_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION);
        verify(membershipRepository).findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID);
        verifyNoMoreInteractions(membershipRepository);
        verifyNoInteractions(taskRepository);
    }

    @Test
    @DisplayName("updateAssignee: requesting user is a MEMBER, not an ADMIN -> MEMBERSHIP_FORBIDDEN_ACTION and the task is never loaded")
    void updateAssignee_whenRequestingUserNotAdmin_throwsForbiddenAction() {

        //given
        when(membershipRepository.findByUserIdAndPlaceId(MEMBER_ID, PLACE_ID))
                .thenReturn(Optional.of(memberMembership));

        //when
        var ex = assertThrows(DonezoException.class,
                () -> taskService.updateAssignee(taskUpdateAssignee, PLACE_ID, TASK_ID, MEMBER_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION);
        verify(membershipRepository).findByUserIdAndPlaceId(MEMBER_ID, PLACE_ID);
        verifyNoMoreInteractions(membershipRepository);
        verifyNoInteractions(taskRepository);
    }

    @Test
    @DisplayName("updateAssignee: task not found in the place -> TASK_NOT_FOUND and no assignee lookup")
    void updateAssignee_whenTaskNotFound_throwsTaskNotFound() {

        //given
        when(membershipRepository.findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));

        when(taskRepository.findWithCreatorByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.empty());

        //when
        var ex = assertThrows(DonezoException.class,
                () -> taskService.updateAssignee(taskUpdateAssignee, PLACE_ID, TASK_ID, ADMIN_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.TASK_NOT_FOUND);
        verify(membershipRepository).findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID);
        verifyNoMoreInteractions(membershipRepository);
    }

    @Test
    @DisplayName("updateAssignee: task is COMPLETED -> TASK_ALREADY_COMPLETED, no assignee lookup and the assignee is unchanged")
    void updateAssignee_whenTaskCompleted_throwsTaskAlreadyCompleted() {

        //given
        task.setStatus(TaskStatus.COMPLETED);
        when(membershipRepository.findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));

        when(taskRepository.findWithCreatorByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.of(task));

        //when
        var ex = assertThrows(DonezoException.class,
                () -> taskService.updateAssignee(taskUpdateAssignee, PLACE_ID, TASK_ID, ADMIN_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.TASK_ALREADY_COMPLETED);
        assertThat(task.getAssignedTo()).isSameAs(memberMembership.getUser());
        verify(membershipRepository).findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID);
        verifyNoMoreInteractions(membershipRepository);
    }

    @Test
    @DisplayName("updateAssignee: new assignee not a member of the place -> MEMBERSHIP_ASSIGNEE_NOT_A_MEMBER and the assignee is unchanged")
    void updateAssignee_whenAssigneeNotMember_throwsAssigneeNotMember() {

        //given
        when(membershipRepository.findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));

        when(taskRepository.findWithCreatorByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.of(task));

        when(membershipRepository.findWithUserByUserIdAndPlaceId(MEMBER_2_ID, PLACE_ID))
                .thenReturn(Optional.empty());

        //when
        var ex = assertThrows(DonezoException.class,
                () -> taskService.updateAssignee(taskUpdateAssignee, PLACE_ID, TASK_ID, ADMIN_ID));

        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_ASSIGNEE_NOT_A_MEMBER);
        assertThat(task.getAssignedTo()).isSameAs(memberMembership.getUser());
    }

    @Test
    @DisplayName("unassignTask: admin unassigns an assigned task -> assignedTo is null on the task and in the response")
    void unassignTask_whenSuccess_setsAssigneeToNull() {

        //given
        assertThat(task.getAssignedTo()).isNotNull();
        when(membershipRepository.findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));

        when(taskRepository.findWithCreatorByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.of(task));

        //when
        var res = taskService.unassignTask(PLACE_ID, TASK_ID, ADMIN_ID);

        //then
        assertThat(task.getAssignedTo()).isNull();
        assertThat(res.assignedTo()).isNull();
        assertThat(res.id()).isEqualTo(TASK_ID);
        assertThat(res.title()).isEqualTo(TASK_TITLE);
        assertThat(res.description()).isEqualTo(TASK_DESCRIPTION);
        assertThat(res.status()).isEqualTo(TASK_STATUS);
        assertThat(res.createdBy().id()).isEqualTo(ADMIN_ID.toString());
        assertThat(res.createdBy().username()).isEqualTo(ADMIN_USERNAME);
    }

    @Test
    @DisplayName("unassignTask: task already unassigned -> succeeds and assignedTo stays null")
    void unassignTask_whenAssigneeIsAlreadyNull_successAndReturnTask() {

        //given
        task.setAssignedTo(null);
        when(membershipRepository.findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));

        when(taskRepository.findWithCreatorByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.of(task));

        //when
        var res = taskService.unassignTask(PLACE_ID, TASK_ID, ADMIN_ID);

        //then
        assertThat(task.getAssignedTo()).isNull();
        assertThat(res.assignedTo()).isNull();
        assertThat(res.id()).isEqualTo(TASK_ID);
        assertThat(res.title()).isEqualTo(TASK_TITLE);
        assertThat(res.description()).isEqualTo(TASK_DESCRIPTION);
        assertThat(res.status()).isEqualTo(TASK_STATUS);
        assertThat(res.createdBy().id()).isEqualTo(ADMIN_ID.toString());
        assertThat(res.createdBy().username()).isEqualTo(ADMIN_USERNAME);
    }

    @Test
    @DisplayName("unassignTask: requesting user not a member (or place does not exist) -> MEMBERSHIP_FORBIDDEN_ACTION and the task is never loaded")
    void unassignTask_whenRequestingUserNotMember_throwsForbiddenAction(){

        //given
        when(membershipRepository.findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.empty());

        //when
        var ex = assertThrows(DonezoException.class,
                () -> taskService.unassignTask(PLACE_ID, TASK_ID, ADMIN_ID ));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION);
        verify(membershipRepository).findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID);
        verifyNoInteractions(taskRepository);
    }

    @Test
    @DisplayName("unassignTask: requesting user is a MEMBER, not an ADMIN -> MEMBERSHIP_FORBIDDEN_ACTION and the task is never loaded")
    void unassignTask_whenRequestingUserNotAdmin_throwsForbiddenAction(){

        //given
        when(membershipRepository.findByUserIdAndPlaceId(MEMBER_ID, PLACE_ID))
                .thenReturn(Optional.of(memberMembership));

        //when
        var ex = assertThrows(DonezoException.class,
                () -> taskService.unassignTask(PLACE_ID, TASK_ID, MEMBER_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION);
        verify(membershipRepository).findByUserIdAndPlaceId(MEMBER_ID, PLACE_ID);
        verifyNoInteractions(taskRepository);
    }

    @Test
    @DisplayName("unassignTask: task not found in the place -> TASK_NOT_FOUND")
    void unassignTask_whenTaskNotFound_throwsTaskNotFound() {

        //given
        when(membershipRepository.findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));

        when(taskRepository.findWithCreatorByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.empty());

        //when
        var ex = assertThrows(DonezoException.class,
                () -> taskService.unassignTask(PLACE_ID, TASK_ID, ADMIN_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.TASK_NOT_FOUND);
    }

    @Test
    @DisplayName("unassignTask: task is COMPLETED -> TASK_ALREADY_COMPLETED and the assignee is unchanged")
    void unassignTask_whenTaskCompleted_throwsTaskAlreadyCompleted() {

        //given
        task.setStatus(TaskStatus.COMPLETED);
        assertThat(task.getAssignedTo()).isNotNull();
        when(membershipRepository.findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));

        when(taskRepository.findWithCreatorByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.of(task));

        //when
        var ex = assertThrows(DonezoException.class,
                () -> taskService.unassignTask(PLACE_ID, TASK_ID, ADMIN_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.TASK_ALREADY_COMPLETED);
        assertThat(task.getAssignedTo()).isSameAs(memberMembership.getUser());
    }


    @Test
    @DisplayName("updateStatus: assignee marks the task COMPLETED -> status is COMPLETED on the task and in the response")
    void updateStatus_whenAssigneeMarksTaskCompleted_updatesTaskStatus(){

        //given
        TaskUpdateStatusDTO req = new TaskUpdateStatusDTO(TaskStatus.COMPLETED);
        assertThat(task.getStatus()).isNotEqualTo(req.status());
        when(membershipRepository.findByUserIdAndPlaceId(MEMBER_ID, PLACE_ID))
                .thenReturn(Optional.of(memberMembership));
        when(taskRepository.findWithCreatorAndAssigneeByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.of(task));

        //when
        TaskResponseDTO res = taskService.updateStatus(req, PLACE_ID, TASK_ID, MEMBER_ID);

        //then
        assertThat(res.id()).isEqualTo(TASK_ID);
        assertThat(res.title()).isEqualTo(TASK_TITLE);
        assertThat(res.status()).isEqualTo(req.status());
        assertThat(task.getStatus()).isEqualTo(req.status());
        assertThat(task.getDescription()).isEqualTo(TASK_DESCRIPTION);
        assertThat(res.description()).isEqualTo(TASK_DESCRIPTION);
    }

    @Test
    @DisplayName("updateStatus: admin marks a task assigned to someone else COMPLETED -> status is COMPLETED on the task and in the response")
    void updateStatus_whenAdminMarksTaskCompleted_updatesTaskStatus(){

        //given
        TaskUpdateStatusDTO req = new TaskUpdateStatusDTO(TaskStatus.COMPLETED);
        assertThat(task.getStatus()).isNotEqualTo(req.status());
        assertThat(task.getAssignedTo().getId()).isNotEqualTo(ADMIN_ID);
        when(membershipRepository.findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));
        when(taskRepository.findWithCreatorAndAssigneeByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.of(task));

        //when
        TaskResponseDTO res = taskService.updateStatus(req, PLACE_ID, TASK_ID, ADMIN_ID);

        //then
        assertThat(res.id()).isEqualTo(TASK_ID);
        assertThat(res.title()).isEqualTo(TASK_TITLE);
        assertThat(res.status()).isEqualTo(req.status());
        assertThat(task.getStatus()).isEqualTo(req.status());
        assertThat(task.getDescription()).isEqualTo(TASK_DESCRIPTION);
        assertThat(res.description()).isEqualTo(TASK_DESCRIPTION);
    }

    @Test
    void updateStatus_whenStatusIsUnchanged_succeedsAndKeepsStatus(){

        //given
        TaskUpdateStatusDTO req = new TaskUpdateStatusDTO(TaskStatus.TODO);
        assertThat(task.getStatus()).isEqualTo(req.status());
        when(membershipRepository.findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));
        when(taskRepository.findWithCreatorAndAssigneeByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.of(task));

        //when
        TaskResponseDTO res = taskService.updateStatus(req, PLACE_ID, TASK_ID, ADMIN_ID);

        //then
        assertThat(res.id()).isEqualTo(TASK_ID);
        assertThat(res.title()).isEqualTo(TASK_TITLE);
        assertThat(task.getStatus()).isEqualTo(TASK_STATUS);
        assertThat(res.status()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    @DisplayName("updateStatus: COMPLETED task set back to TODO -> the task is reopened")
    void updateStatus_whenTaskIsReopened_updatesTaskStatus(){

        //given
        task.setStatus(TaskStatus.COMPLETED);
        TaskUpdateStatusDTO req = new TaskUpdateStatusDTO(TaskStatus.TODO);
        assertThat(task.getStatus()).isNotEqualTo(req.status());
        when(membershipRepository.findByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));
        when(taskRepository.findWithCreatorAndAssigneeByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.of(task));

        //when
        TaskResponseDTO res = taskService.updateStatus(req, PLACE_ID, TASK_ID, ADMIN_ID);

        //then
        assertThat(res.id()).isEqualTo(TASK_ID);
        assertThat(res.title()).isEqualTo(TASK_TITLE);
        assertThat(res.status()).isEqualTo(req.status());
        assertThat(task.getStatus()).isEqualTo(req.status());
        assertThat(task.getDescription()).isEqualTo(TASK_DESCRIPTION);
        assertThat(res.description()).isEqualTo(TASK_DESCRIPTION);
    }

    @Test
    @DisplayName("updateStatus: requesting user not a member (or place does not exist) -> MEMBERSHIP_FORBIDDEN_ACTION and the task is never loaded")
    void updateStatus_whenNotAMemberOfPlace_throwsForbiddenAction(){

        //given
        TaskUpdateStatusDTO req = new TaskUpdateStatusDTO(TaskStatus.COMPLETED);
        when(membershipRepository.findByUserIdAndPlaceId(MEMBER_ID, PLACE_ID))
                .thenReturn(Optional.empty());

        DonezoException ex = assertThrows(DonezoException.class,
                () -> taskService.updateStatus(req, PLACE_ID, TASK_ID, MEMBER_ID));

        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION);
        verifyNoInteractions(taskRepository);
    }

    @Test
    @DisplayName("updateStatus: requesting user is a MEMBER but not the assignee -> MEMBERSHIP_FORBIDDEN_ACTION and the status is unchanged")
    void updateStatus_whenNotAssigneeOrAdmin_throwsForbiddenAction(){

        //given
        TaskUpdateStatusDTO req = new TaskUpdateStatusDTO(TaskStatus.COMPLETED);
        assertThat(task.getStatus()).isNotEqualTo(req.status());
        when(membershipRepository.findByUserIdAndPlaceId(MEMBER_2_ID, PLACE_ID))
                .thenReturn(Optional.of(member2Membership));
        when(taskRepository.findWithCreatorAndAssigneeByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.of(task));

        //when
        DonezoException ex = assertThrows(DonezoException.class,
                ()-> taskService.updateStatus(req, PLACE_ID, TASK_ID, MEMBER_2_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION);
        assertThat(task.getStatus()).isEqualTo(TASK_STATUS);
    }

    @Test
    @DisplayName("updateStatus: task not found in the place -> TASK_NOT_FOUND")
    void updateStatus_whenTaskNotFound_throwsTaskNotFound(){

        //given
        TaskUpdateStatusDTO req = new TaskUpdateStatusDTO(TaskStatus.COMPLETED);
        when(membershipRepository.findByUserIdAndPlaceId(MEMBER_ID, PLACE_ID))
                .thenReturn(Optional.of(memberMembership));
        when(taskRepository.findWithCreatorAndAssigneeByIdAndPlaceId(TASK_ID, PLACE_ID))
                .thenReturn(Optional.empty());

        //when
        DonezoException ex = assertThrows(DonezoException.class,
                () -> taskService.updateStatus(req, PLACE_ID, TASK_ID, MEMBER_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.TASK_NOT_FOUND);
    }

    @Test
    @DisplayName("updateStatus: task is unassigned and requesting user is a MEMBER -> MEMBERSHIP_FORBIDDEN_ACTION and the status is unchanged")
    void updateStatus_whenAssigneeIsNullAndRequestedByRegularMember_throwsForbiddenAction(){

        //given
        task.setAssignedTo(null);
        TaskUpdateStatusDTO req = new TaskUpdateStatusDTO(TaskStatus.COMPLETED);
        assertThat(task.getStatus()).isNotEqualTo(req.status());
        when(membershipRepository.findByUserIdAndPlaceId(MEMBER_ID, PLACE_ID))
                .thenReturn(Optional.of(memberMembership));
        when(taskRepository.findWithCreatorAndAssigneeByIdAndPlaceId(TASK_ID,PLACE_ID))
                .thenReturn(Optional.of(task));

        DonezoException ex = assertThrows(DonezoException.class,
                () -> taskService.updateStatus(req, PLACE_ID, TASK_ID, MEMBER_ID));

        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION);
        assertThat(task.getStatus()).isEqualTo(TASK_STATUS);
    }
}
