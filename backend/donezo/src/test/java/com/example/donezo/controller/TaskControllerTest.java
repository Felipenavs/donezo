package com.example.donezo.controller;

import com.example.donezo.config.SecurityConfig;
import com.example.donezo.dto.*;
import com.example.donezo.entity.DonezoUser;
import com.example.donezo.entity.enums.TaskStatus;
import com.example.donezo.exception.DonezoException;
import com.example.donezo.exception.enums.DonezoError;
import com.example.donezo.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;

import java.time.Instant;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(controllers = TaskController.class)
@Import(SecurityConfig.class)
public class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private TaskService taskService;

    private static final UUID NEW_USER_ID = UUID.fromString("41111111-1111-1111-1111-111111111111");
    private static final UUID PLACE_ID = UUID.fromString("31111111-1111-1111-1111-111111111111");

    private static final UUID ADMIN_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MEMBER_ID = UUID.fromString("21111111-1111-1111-1111-111111111111");

    private static final String ADMIN_USERNAME = "admin-username";
    private static final String MEMBER_USERNAME = "member-username";


    private static final long TASK_ID = 3;
    private static final String TASK_TITLE = "Task Title";
    private static final String TASK_DESCRIPTION = "Task Description";
    private static final TaskStatus TASK_STATUS = TaskStatus.TODO;
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");

    private static final String CREATE_TASK_REQUEST = """
            {
            "title": "%s",
            "description": "%s",
            "assignedToId": "%s"
            }
            """.formatted(TASK_TITLE, TASK_DESCRIPTION, MEMBER_ID.toString());

    private static final String CREATE_TASK_REQUEST_NO_ASSIGNEE = """
            {
            "title": "%s",
            "description": "%s",
            "assignedToId": null
            }
            """.formatted(TASK_TITLE, TASK_DESCRIPTION);

    private static final String UPDATE_ASSIGNEE_REQUEST = """
            {
            "assignedToId": "%s"
            }
            """;

    private static final String UPDATE_TASK_STATUS_REQUEST = """
            {
            "status": "%s"
            }
            """;

    TaskCreateRequestDTO taskCreateRequestDTO;
    TaskCreateRequestDTO taskCreateRequestWithNoAssigneeDTO;
    TaskResponseDTO taskResponseDTO;
    TaskResponseDTO taskResponseWithNoAssigneeDTO;
    TaskUpdateAssigneeDTO taskUpdateAssigneeDTO;

    @BeforeEach
    void setUp() {

        DonezoUser adminUser = new DonezoUser();
        adminUser.setUsername(ADMIN_USERNAME);
        ReflectionTestUtils.setField(adminUser, "id", ADMIN_ID);

        DonezoUser memberUser = new DonezoUser();
        memberUser.setUsername(MEMBER_USERNAME);
        ReflectionTestUtils.setField(memberUser, "id", MEMBER_ID);


        taskCreateRequestDTO = new TaskCreateRequestDTO(TASK_TITLE, TASK_DESCRIPTION, MEMBER_ID);
        taskCreateRequestWithNoAssigneeDTO = new TaskCreateRequestDTO(TASK_TITLE, TASK_DESCRIPTION, null);
        taskResponseDTO = new TaskResponseDTO(
                TASK_ID,
                TASK_TITLE,
                TASK_DESCRIPTION,
                TASK_STATUS,
                CREATED_AT,
                new UserTaskDTO(adminUser.getId().toString(), adminUser.getUsername()),
                new UserTaskDTO(memberUser.getId().toString(), memberUser.getUsername())
        );

        taskResponseWithNoAssigneeDTO = new TaskResponseDTO(
                TASK_ID,
                TASK_TITLE,
                TASK_DESCRIPTION,
                TASK_STATUS,
                CREATED_AT,
                new UserTaskDTO(adminUser.getId().toString(), adminUser.getUsername()),
                null
        );

        taskUpdateAssigneeDTO = new TaskUpdateAssigneeDTO(NEW_USER_ID);
    }

    @Test
    @DisplayName("createTask: valid request with token -> 201 with the task, and the service gets the body, the place id from the URL and the user id from the token")
    void createTask_whenValidRequestAndPlaceIdWithToken_returns201() throws Exception {
        //given
        when(taskService.createTask(any(TaskCreateRequestDTO.class), any(UUID.class), any(UUID.class)))
                .thenReturn(taskResponseDTO);

        //when + then
        mockMvc.perform(post("/places/{placeId}/tasks", PLACE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_TASK_REQUEST)
                        .with(jwt().jwt(j -> j.subject(ADMIN_ID.toString()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(TASK_ID))
                .andExpect(jsonPath("$.title").value(TASK_TITLE))
                .andExpect(jsonPath("$.description").value(TASK_DESCRIPTION))
                .andExpect(jsonPath("$.status").value(TASK_STATUS.toString()))
                .andExpect(jsonPath("$.createdAt").value(CREATED_AT.toString()))
                .andExpect(jsonPath("$.createdBy.id").value(ADMIN_ID.toString()))
                .andExpect(jsonPath("$.createdBy.username").value(ADMIN_USERNAME))
                .andExpect(jsonPath("$.assignedTo.id").value(MEMBER_ID.toString()))
                .andExpect(jsonPath("$.assignedTo.username").value(MEMBER_USERNAME));

        verify(taskService).createTask(taskCreateRequestDTO, PLACE_ID, ADMIN_ID);
    }

    @Test
    @DisplayName("createTask: valid request without assignee -> 201 with assignedTo as null, and the service gets a null assignee id")
    void createTask_whenValidRequestAndPlaceIdWithTokenAndNoAssignee_returns201() throws Exception {
        //given
        when(taskService.createTask(any(TaskCreateRequestDTO.class), any(UUID.class), any(UUID.class)))
                .thenReturn(taskResponseWithNoAssigneeDTO);

        //when + then
        mockMvc.perform(post("/places/{placeId}/tasks", PLACE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_TASK_REQUEST_NO_ASSIGNEE)
                        .with(jwt().jwt(j -> j.subject(ADMIN_ID.toString()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(TASK_ID))
                .andExpect(jsonPath("$.title").value(TASK_TITLE))
                .andExpect(jsonPath("$.description").value(TASK_DESCRIPTION))
                .andExpect(jsonPath("$.status").value(TASK_STATUS.toString()))
                .andExpect(jsonPath("$.createdAt").value(CREATED_AT.toString()))
                .andExpect(jsonPath("$.createdBy.id").value(ADMIN_ID.toString()))
                .andExpect(jsonPath("$.createdBy.username").value(ADMIN_USERNAME))
                .andExpect(jsonPath("$.assignedTo").value(nullValue()));

        verify(taskService).createTask(taskCreateRequestWithNoAssigneeDTO, PLACE_ID, ADMIN_ID);
    }

    @Test
    @DisplayName("createTask: no token -> 401 and the service is not called")
    void createTask_whenNoToken_returns401() throws Exception {

        mockMvc.perform(post("/places/{placeId}/tasks", PLACE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_TASK_REQUEST))
                .andExpect(status().isUnauthorized());

        verify(taskService, never()).createTask(any(TaskCreateRequestDTO.class), any(UUID.class), any(UUID.class));
    }

    @Test
    @DisplayName("createTask: user not a member, not an admin, or place not found -> 403 MEMBERSHIP_FORBIDDEN_ACTION")
    void createTask_whenRequestingUserNotAMemberOrAdminOrPlaceNoExists_returns403() throws Exception {

        when(taskService.createTask(any(TaskCreateRequestDTO.class), any(UUID.class), any(UUID.class))).
                thenThrow(new DonezoException(DonezoError.MEMBERSHIP_FORBIDDEN_ACTION));

        mockMvc.perform(post("/places/{placeId}/tasks", PLACE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_TASK_REQUEST)
                        .with(jwt().jwt(j -> j.subject(MEMBER_ID.toString()))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("MEMBERSHIP_FORBIDDEN_ACTION"));
    }

    @Test
    @DisplayName("createTask: assignee not a member of the place -> 400 MEMBERSHIP_ASSIGNEE_NOT_A_MEMBER")
    void createTask_whenAssigneeNotAMember_returns400() throws Exception {

        when(taskService.createTask(any(TaskCreateRequestDTO.class), any(UUID.class), any(UUID.class))).
                thenThrow(new DonezoException(DonezoError.MEMBERSHIP_ASSIGNEE_NOT_A_MEMBER));

        mockMvc.perform(post("/places/{placeId}/tasks", PLACE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_TASK_REQUEST)
                        .with(jwt().jwt(j -> j.subject(MEMBER_ID.toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MEMBERSHIP_ASSIGNEE_NOT_A_MEMBER"));
    }

    @Test
    @DisplayName("createTask: place id in the URL is not a UUID -> 400 INVALID_PARAMETER and the service is not called")
    void createTask_whenPlaceIdNotAUuid_returns400() throws Exception {

        mockMvc.perform(post("/places/{placeId}/tasks", "not-an-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_TASK_REQUEST)
                        .with(jwt().jwt(j -> j.subject(ADMIN_ID.toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verify(taskService, never()).createTask(any(TaskCreateRequestDTO.class), any(UUID.class), any(UUID.class));
    }

    @Test
    @DisplayName("createTask: title with surrounding spaces and blank description -> the service gets the trimmed title and a null description")
    void createTask_whenRequestNormalizationHappens_returns201andNormalizedFieldsPassedToService() throws Exception {

        when(taskService.createTask(any(TaskCreateRequestDTO.class), any(UUID.class), any(UUID.class)))
                .thenReturn(taskResponseDTO);

        mockMvc.perform(post("/places/{placeId}/tasks", PLACE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "title": "  Task title  ",
                                "description": "  ",
                                "assignedToId": null
                                }
                                """)
                        .with(jwt().jwt(j -> j.subject(MEMBER_ID.toString()))))
                .andExpect(status().isCreated());

        ArgumentCaptor<TaskCreateRequestDTO> captor = ArgumentCaptor.forClass(TaskCreateRequestDTO.class);
        verify(taskService).createTask(captor.capture(), any(UUID.class), any(UUID.class));
        TaskCreateRequestDTO req = captor.getValue();
        assertThat(req.title()).isEqualTo("Task title");
        assertThat(req.description()).isNull();
    }

    static Stream<Arguments> taskRequestIssue() {
        return Stream.of(
                Arguments.of("Title missing",
                        "{}",
                        "VALIDATION_FAILED"),
                Arguments.of("Title is null",
                        """
                                {
                                 "title": null,
                                 "description": "",
                                 "assignedToId": "%s"
                                 }
                                """.formatted(MEMBER_ID),
                        "VALIDATION_FAILED"),
                Arguments.of("Title is blank",
                        """
                                {
                                 "title": "   ",
                                 "description": "",
                                 "assignedToId": "%s"
                                 }
                                """.formatted(MEMBER_ID),
                        "VALIDATION_FAILED"),
                Arguments.of("Title has 1 character",
                        """
                                {
                                "title": "b",
                                "description": "",
                                "assignedToId": "%s"
                                 }
                                """.formatted(MEMBER_ID),
                        "VALIDATION_FAILED"),
                Arguments.of("Title has 256 characters",
                        """
                                {
                                "title": "%s",
                                "description": "",
                                "assignedToId": "%s"
                                 }
                                """.formatted("A".repeat(256), MEMBER_ID),
                        "VALIDATION_FAILED"),
                Arguments.of("Title has 1 character after trimming",
                        """
                                {
                                "title": "  a  ",
                                "description": "",
                                "assignedToId": "%s"
                                 }
                                """.formatted(MEMBER_ID),
                        "VALIDATION_FAILED"),
                Arguments.of("Malformed JSON",
                        """
                                {
                                "title "Task Title   }
                                """,
                        "INVALID_REQUEST_BODY"
                ),
                Arguments.of("AssignedTo is not an UUID",
                        """
                                {
                                "title": "Task Title",
                                "description": "",
                                "assignedToId": "not-an-uuid"
                                 }
                                """,
                        "INVALID_REQUEST_BODY"
                )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("taskRequestIssue")
    @DisplayName("createTask: invalid or unreadable body -> 400 with VALIDATION_FAILED or INVALID_REQUEST_BODY and the service is not called")
    void createTask_whenInvalidRequest_returns400(String label, String body, String code) throws Exception {

        mockMvc.perform(post("/places/{placeId}/tasks", PLACE_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(jwt().jwt(j -> j.subject(ADMIN_ID.toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(code));

        verify(taskService, never()).createTask(any(TaskCreateRequestDTO.class), any(UUID.class), any(UUID.class));
    }

    @Test
    @DisplayName("updateAssignee: valid request with token -> 200 with the task, and the service gets the body, the place and task ids from the URL and the user id from the token")
    void updateTaskAssignee_whenValidRequestAndWithToken_returns200AndTaskUpdated() throws Exception {

        TaskResponseDTO res = new TaskResponseDTO(
                TASK_ID,
                TASK_TITLE,
                TASK_DESCRIPTION,
                TASK_STATUS, CREATED_AT,
                new UserTaskDTO(ADMIN_ID.toString(), "admin"),
                new UserTaskDTO(NEW_USER_ID.toString(), "user"));

        when(taskService.updateAssignee(any(TaskUpdateAssigneeDTO.class), any(UUID.class), any(Long.class), any(UUID.class)))
                .thenReturn(res);

        mockMvc.perform(put("/places/{placeId}/tasks/{taskId}/assignee", PLACE_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_ASSIGNEE_REQUEST.formatted(NEW_USER_ID))
                        .with(jwt().jwt(j -> j.subject(ADMIN_ID.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedTo.id").value(NEW_USER_ID.toString()));

        verify(taskService).updateAssignee(taskUpdateAssigneeDTO, PLACE_ID, TASK_ID, ADMIN_ID);
    }

    @Test
    @DisplayName("updateAssignee: no token -> 401 and the service is not called")
    void updateTaskAssignee_whenNoToken_returns401() throws Exception {

        mockMvc.perform(put("/places/{placeId}/tasks/{taskId}/assignee", PLACE_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_ASSIGNEE_REQUEST.formatted(NEW_USER_ID)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(taskService);
    }

    static Stream<Arguments> taskUpdateErrors() {
        return Stream.of(
                Arguments.of("Task not found, returns 404",
                        DonezoError.TASK_NOT_FOUND,
                        MockMvcResultMatchers.status().isNotFound(),
                        "TASK_NOT_FOUND"),
                Arguments.of("Task marked as completed, returns 409",
                        DonezoError.TASK_ALREADY_COMPLETED,
                        MockMvcResultMatchers.status().isConflict(),
                        "TASK_ALREADY_COMPLETED"),
                Arguments.of("Assignee not a member of the place, returns 400",
                        DonezoError.MEMBERSHIP_ASSIGNEE_NOT_A_MEMBER,
                        MockMvcResultMatchers.status().isBadRequest(),
                        "MEMBERSHIP_ASSIGNEE_NOT_A_MEMBER"),
                Arguments.of("Requesting user is not a member of the place or not an admin of the place or the place doesnt exist, returns 403",
                        DonezoError.MEMBERSHIP_FORBIDDEN_ACTION,
                        MockMvcResultMatchers.status().isForbidden(),
                        "MEMBERSHIP_FORBIDDEN_ACTION")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("taskUpdateErrors")
    @DisplayName("updateAssignee: service rejects the request -> the error's status and code")
    void updateTaskAssignee_whenBusinessError_returnsError(String label, DonezoError error, ResultMatcher status, String code) throws Exception {

        when(taskService.updateAssignee(any(TaskUpdateAssigneeDTO.class), any(UUID.class), any(Long.class), any(UUID.class)))
                .thenThrow(new DonezoException(error));

        mockMvc.perform(put("/places/{placeId}/tasks/{taskId}/assignee", PLACE_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_ASSIGNEE_REQUEST.formatted(NEW_USER_ID))
                        .with(jwt().jwt(j -> j.subject(ADMIN_ID.toString()))))
                .andExpect(status)
                .andExpect(jsonPath("$.code").value(code));
    }

    static Stream<Arguments> taskUpdateIssues() {
        return Stream.of(
                Arguments.of("AssignedToId field is missing",
                        "{}",
                        "VALIDATION_FAILED"),
                Arguments.of("AssignedToId field is null",
                        """
                                {
                                "assignedToId": null
                                }
                                """,
                        "VALIDATION_FAILED"),
                Arguments.of("Typo in the field name",
                        """
                                {
                                "assignedTo": "41111111-1111-1111-1111-111111111111"
                                }
                                """,
                        "VALIDATION_FAILED"),
                Arguments.of("Assigned user id not an UUID",
                        """
                                {
                                "assignedToId": "not-an-uuid"
                                }
                                """,
                        "INVALID_REQUEST_BODY"),

                Arguments.of("Malformed JSON",
                        """
                                {
                                "assignedToId "malformed json",
                                
                                """,
                        "INVALID_REQUEST_BODY")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("taskUpdateIssues")
    @DisplayName("updateAssignee: invalid or unreadable body -> 400 with VALIDATION_FAILED or INVALID_REQUEST_BODY and the service is not called")
    void updateTaskAssignee_whenInvalidRequestBody_returns400(String label, String body, String error) throws Exception {

        mockMvc.perform(put("/places/{placeId}/tasks/{taskId}/assignee", PLACE_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(jwt().jwt(j -> j.subject(ADMIN_ID.toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(error));

        verifyNoInteractions(taskService);
    }

    @Test
    @DisplayName("updateAssignee: task id in the URL is not a number -> 400 INVALID_PARAMETER and the service is not called")
    void updateTaskAssignee_whenTaskIdNotANumber_returns400() throws Exception {

        mockMvc.perform(put("/places/{placeId}/tasks/{taskId}/assignee", PLACE_ID, "not-a-number")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_ASSIGNEE_REQUEST.formatted(NEW_USER_ID))
                        .with(jwt().jwt(j -> j.subject(ADMIN_ID.toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(taskService);
    }

    @Test
    @DisplayName("unassignTask: valid request with token -> 200 with assignedTo as null, and the service gets the place and task ids from the URL and the user id from the token")
    void unassignTask_whenSuccess_returns200AndTaskUnassigned() throws Exception {
        //given
        when(taskService.unassignTask(any(UUID.class), any(Long.class), any(UUID.class)))
                .thenReturn(taskResponseWithNoAssigneeDTO);

        //when + then
        mockMvc.perform(delete("/places/{placeId}/tasks/{taskId}/assignee", PLACE_ID, TASK_ID)
                        .with(jwt().jwt(j -> j.subject(ADMIN_ID.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedTo").value(nullValue()));

        verify(taskService).unassignTask(PLACE_ID, TASK_ID, ADMIN_ID);
    }

    @Test
    @DisplayName("unassignTask: no token -> 401 and the service is not called")
    void unassignTask_whenNoToken_returns401() throws Exception {
        // given, when + then
        mockMvc.perform(delete("/places/{placeId}/tasks/{taskId}/assignee", PLACE_ID, TASK_ID))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(taskService);
    }

    static Stream<Arguments> unassignTaskErrors() {
        return Stream.of(
                Arguments.of("Task not found, returns 404",
                        DonezoError.TASK_NOT_FOUND,
                        MockMvcResultMatchers.status().isNotFound(),
                        "TASK_NOT_FOUND"),
                Arguments.of("Task marked as completed, returns 409",
                        DonezoError.TASK_ALREADY_COMPLETED,
                        MockMvcResultMatchers.status().isConflict(),
                        "TASK_ALREADY_COMPLETED"),
                Arguments.of("Requesting user is not a member of the place or not an admin of the place or the place doesnt exist, returns 403",
                        DonezoError.MEMBERSHIP_FORBIDDEN_ACTION,
                        MockMvcResultMatchers.status().isForbidden(),
                        "MEMBERSHIP_FORBIDDEN_ACTION")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("unassignTaskErrors")
    @DisplayName("unassignTask: service rejects the request -> the error's status and code")
    void unassignTask_whenBusinessError_returnsError(String label, DonezoError error, ResultMatcher status, String code) throws Exception {

        when(taskService.unassignTask(any(UUID.class), any(Long.class), any(UUID.class)))
                .thenThrow(new DonezoException(error));

        mockMvc.perform(delete("/places/{placeId}/tasks/{taskId}/assignee", PLACE_ID, TASK_ID)
                        .with(jwt().jwt(j -> j.subject(ADMIN_ID.toString()))))
                .andExpect(status)
                .andExpect(jsonPath("$.code").value(code));
    }

    @Test
    @DisplayName("updateStatus: valid request with token -> 200 with the task, and the service gets the body, the place and task ids from the URL and the user id from the token")
    void updateStatus_whenValidRequestAndWithToken_returns200AndTaskUpdated() throws Exception{

        TaskUpdateStatusDTO req = new TaskUpdateStatusDTO(TaskStatus.COMPLETED);
        TaskResponseDTO res = new TaskResponseDTO(TASK_ID, TASK_TITLE, TASK_DESCRIPTION, TaskStatus.COMPLETED, CREATED_AT, null, null);
        when(taskService.updateStatus(req, PLACE_ID, TASK_ID, MEMBER_ID))
                .thenReturn(res);

        mockMvc.perform(put("/places/{placeId}/tasks/{taskId}/status", PLACE_ID, TASK_ID)
                .with(jwt().jwt(j -> j.subject(MEMBER_ID.toString())))
                .contentType(MediaType.APPLICATION_JSON)
                .content(UPDATE_TASK_STATUS_REQUEST.formatted(TaskStatus.COMPLETED)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(TASK_ID))
                .andExpect(jsonPath("$.title").value(TASK_TITLE))
                .andExpect(jsonPath("$.description").value(TASK_DESCRIPTION))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    @DisplayName("updateStatus: no token -> 401 and the service is not called")
    void updateStatus_whenNoToken_returns401() throws Exception{

        mockMvc.perform(put("/places/{placeId}/tasks/{taskId}/status", PLACE_ID, TASK_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(UPDATE_TASK_STATUS_REQUEST.formatted(TaskStatus.COMPLETED)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(taskService);
    }

    @Test
    @DisplayName("updateStatus: task id in the URL is not a number -> 400 INVALID_PARAMETER and the service is not called")
    void updateStatus_whenTaskIdNotANumber_returns400() throws Exception{

        mockMvc.perform(put("/places/{placeId}/tasks/{taskId}/status", PLACE_ID, "not-a-number")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_TASK_STATUS_REQUEST.formatted(TaskStatus.COMPLETED))
                        .with(jwt().jwt(j->j.subject(ADMIN_ID.toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(taskService);
    }

    @Test
    @DisplayName("updateStatus: place id in the URL is not a UUID -> 400 INVALID_PARAMETER and the service is not called")
    void updateStatus_whenPlaceIdNotAUuid_returns400() throws Exception{

        mockMvc.perform(put("/places/{placeId}/tasks/{taskId}/status", "not-an-uuid", TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_TASK_STATUS_REQUEST.formatted(TaskStatus.COMPLETED))
                        .with(jwt().jwt(j->j.subject(ADMIN_ID.toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(taskService);
    }

    static Stream<Arguments> updateTaskStatusIssues() {
        return Stream.of(
                Arguments.of("status field is missing",
                        "{}",
                        "VALIDATION_FAILED"),
                Arguments.of("status field is null",
                        """
                                {
                                "status": null
                                }
                                """,
                        "VALIDATION_FAILED"),
                Arguments.of("Typo in the field name",
                        """
                                {
                                "stat": "COMPLETED"
                                }
                                """,
                        "VALIDATION_FAILED"),
                Arguments.of("Status is not a valid value",
                        """
                                {
                                "status": "not-a-real-task-status"
                                }
                                """,
                        "INVALID_REQUEST_BODY"),

                Arguments.of("Malformed JSON",
                        """
                                {
                                "status "malformed json",
                                
                                """,
                        "INVALID_REQUEST_BODY")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("updateTaskStatusIssues")
    @DisplayName("updateStatus: invalid or unreadable body -> 400 with VALIDATION_FAILED or INVALID_REQUEST_BODY and the service is not called")
    void updateStatus_whenInvalidRequestBody_returns400(String label, String body, String error) throws Exception {

        mockMvc.perform(put("/places/{placeId}/tasks/{taskId}/status", PLACE_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(jwt().jwt(j -> j.subject(ADMIN_ID.toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(error));

        verifyNoInteractions(taskService);
    }

    static Stream<Arguments> updateTaskStatusErrors() {
        return Stream.of(
                Arguments.of("Task not found, returns 404",
                        DonezoError.TASK_NOT_FOUND,
                        MockMvcResultMatchers.status().isNotFound(),
                        "TASK_NOT_FOUND"),
                Arguments.of("Requesting user is not the assignee or an admin of the place, returns 403",
                        DonezoError.MEMBERSHIP_FORBIDDEN_ACTION,
                        MockMvcResultMatchers.status().isForbidden(),
                        "MEMBERSHIP_FORBIDDEN_ACTION")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("updateTaskStatusErrors")
    @DisplayName("updateStatus: service rejects the request -> the error's status and code")
    void updateStatus_whenBusinessError_returnsError(String label, DonezoError error, ResultMatcher status, String code) throws Exception {

        when(taskService.updateStatus(any(TaskUpdateStatusDTO.class), any(UUID.class), any(Long.class), any(UUID.class)))
                .thenThrow(new DonezoException(error));

        mockMvc.perform(put("/places/{placeId}/tasks/{taskId}/status", PLACE_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_TASK_STATUS_REQUEST.formatted(TaskStatus.COMPLETED))
                        .with(jwt().jwt(j -> j.subject(ADMIN_ID.toString()))))
                .andExpect(status)
                .andExpect(jsonPath("$.code").value(code));
    }
}
