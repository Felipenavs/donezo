package com.example.donezo.service.impl;

import com.example.donezo.dto.TaskCreateRequestDTO;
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

    private static final String ADMIN_USERNAME = "admin-username";
    private static final String MEMBER_USERNAME = "member-username";


    private static final long TASK_ID = 3;
    private static final String TASK_TITLE = "Limpiar cocina";
    private static final String TASK_DESCRIPTION = "Limpiar cocina y las ollas tambien";
    private static final TaskStatus TASK_STATUS = TaskStatus.TODO;

    Membership adminMembership;
    Membership memberMembership;
    Place place;
    TaskCreateRequestDTO request;
    TaskCreateRequestDTO requestWithoutAssignee;

    @BeforeEach
    void setUp() {

        DonezoUser adminUser = new DonezoUser();
        adminUser.setUsername(ADMIN_USERNAME);
        ReflectionTestUtils.setField(adminUser, "id", ADMIN_ID);

        DonezoUser memberUser = new DonezoUser();
        memberUser.setUsername(MEMBER_USERNAME);
        ReflectionTestUtils.setField(memberUser, "id", MEMBER_ID);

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

        request = new TaskCreateRequestDTO(TASK_TITLE, TASK_DESCRIPTION, MEMBER_ID);
        requestWithoutAssignee = new TaskCreateRequestDTO(TASK_TITLE, TASK_DESCRIPTION, null);
    }


    @Test
    @DisplayName("createTask: admin with a member as assignee -> saves a TODO task created by the admin and assigned to the member, and returns it")
    void createTask_whenValidAdminWithAssignee_savesTask(){

        //given
        Instant now = Instant.now();
        when(membershipRepository.findWithUserAndPlaceByUserIdAndPlaceId(ADMIN_ID, PLACE_ID))
                .thenReturn(Optional.of(adminMembership));

        when(membershipRepository.findWithUserAndPlaceByUserIdAndPlaceId(MEMBER_ID, PLACE_ID))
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
        verify(membershipRepository).findWithUserAndPlaceByUserIdAndPlaceId(MEMBER_ID, PLACE_ID);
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

        when(membershipRepository.findWithUserAndPlaceByUserIdAndPlaceId(MEMBER_ID, PLACE_ID))
                .thenReturn(Optional.empty());

        var ex = assertThrows(DonezoException.class,
                () -> taskService.createTask(request, PLACE_ID, ADMIN_ID));

        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_ASSIGNEE_NOT_A_MEMBER);
        verify(taskRepository, never()).save(any(Task.class));
        verify(membershipRepository).findWithUserAndPlaceByUserIdAndPlaceId(ADMIN_ID, PLACE_ID);
        verify(membershipRepository).findWithUserAndPlaceByUserIdAndPlaceId(MEMBER_ID, PLACE_ID);
        verifyNoMoreInteractions(membershipRepository);
    }
}
