package com.example.donezo.controller;

import com.example.donezo.config.SecurityConfig;
import com.example.donezo.dto.*;
import com.example.donezo.entity.DonezoUser;
import com.example.donezo.entity.Membership;
import com.example.donezo.entity.Place;
import com.example.donezo.entity.enums.MembershipRole;
import com.example.donezo.entity.enums.TaskStatus;
import com.example.donezo.exception.DonezoException;
import com.example.donezo.exception.enums.DonezoError;
import com.example.donezo.service.PlaceService;
import com.example.donezo.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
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
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = PlaceController.class)
@Import(SecurityConfig.class)
public class PlaceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private PlaceService placeService;

    @MockitoBean
    private TaskService taskService;

    private static final UUID USER_ID = UUID.fromString("41111111-1111-1111-1111-111111111111");
    private static final UUID PLACE_ID = UUID.fromString("31111111-1111-1111-1111-111111111111");
    private static final String PLACE_NAME = "Casa";
    private static final String INVITE_CODE = "GOODCODE";


    private static final UUID ADMIN_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MEMBER_ID = UUID.fromString("21111111-1111-1111-1111-111111111111");

    private static final String ADMIN_USERNAME = "admin-username";
    private static final String MEMBER_USERNAME = "member-username";


    private static final long TASK_ID = 3;
    private static final String TASK_TITLE = "Task Title";
    private static final String TASK_DESCRIPTION = "Task Description";
    private static final TaskStatus TASK_STATUS = TaskStatus.TODO;
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");

    private static final String CREATE_PLACE_REQUEST = """
            {
            "name": "Casa"
            }
            """;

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

    Membership adminMembership;
    Membership memberMembership;
    Place place;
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

        place = new Place();
        place.setName(PLACE_NAME);
        place.setInviteCode(INVITE_CODE);
        ReflectionTestUtils.setField(place, "id", PLACE_ID);

        adminMembership = new Membership();
        adminMembership.setRole(MembershipRole.ADMIN);
        adminMembership.setUser(adminUser);
        adminMembership.setPlace(place);

        memberMembership = new Membership();
        memberMembership.setRole(MembershipRole.MEMBER);
        memberMembership.setUser(memberUser);
        memberMembership.setPlace(place);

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

        taskUpdateAssigneeDTO = new TaskUpdateAssigneeDTO(USER_ID);
    }

    @Test
    @DisplayName("createPlace: valid request with token -> 201 with the place, and the service gets the user id from the token")
    void createPlace_whenValidRequestWithValidToken_returns201AndPlace() throws Exception {

        PlaceResponseDTO res = new PlaceResponseDTO(PLACE_ID.toString(), PLACE_NAME, INVITE_CODE);
        when(placeService.createPlace(any(PlaceCreateRequestDTO.class), any(UUID.class))).thenReturn(res);

        mockMvc.perform(post("/places")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_PLACE_REQUEST)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(PLACE_NAME))
                .andExpect(jsonPath("$.inviteCode").value(INVITE_CODE))
                .andExpect(jsonPath("$.id").value(PLACE_ID.toString()));

        verify(placeService).createPlace(new PlaceCreateRequestDTO(PLACE_NAME), USER_ID);
    }

    @Test
    @DisplayName("createPlace: name with surrounding spaces -> the service gets the trimmed name")
    void createPlace_whenNameHasSurroundingSpaces_passesTrimmedNameToService() throws Exception {

        PlaceResponseDTO res = new PlaceResponseDTO(PLACE_ID.toString(), PLACE_NAME, INVITE_CODE);
        when(placeService.createPlace(any(PlaceCreateRequestDTO.class), any(UUID.class))).thenReturn(res);

        mockMvc.perform(post("/places")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                "name": "   Casa   "
                                }
                                """)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isCreated());


        verify(placeService).createPlace(new PlaceCreateRequestDTO(PLACE_NAME), USER_ID);
    }

    @Test
    @DisplayName("createPlace: user from the token not found -> 401 AUTH_USER_NOT_FOUND")
    void createPlace_whenUserFromTokenNotFound_returns401() throws Exception {

        when(placeService.createPlace(any(PlaceCreateRequestDTO.class), any(UUID.class)))
                .thenThrow(new DonezoException(DonezoError.AUTH_USER_NOT_FOUND));

        mockMvc.perform(post("/places")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_PLACE_REQUEST)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("createPlace: user already has a place with that name -> 409 PLACE_NAME_AND_USER_COMBINATION_ALREADY_IN_USE")
    void createPlace_whenUserHasPlaceWithSameName_returns409() throws Exception {
        when(placeService.createPlace(any(PlaceCreateRequestDTO.class), any(UUID.class)))
                .thenThrow(new DonezoException(DonezoError.PLACE_NAME_AND_USER_COMBINATION_ALREADY_IN_USE));

        mockMvc.perform(post("/places")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_PLACE_REQUEST)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLACE_NAME_AND_USER_COMBINATION_ALREADY_IN_USE"));
    }

    @Test
    @DisplayName("createPlace: all invite codes taken -> 500 INTERNAL_SERVER_ERROR without the exception message")
    void createPlace_whenAllCodesTaken_returns500() throws Exception {

        when(placeService.createPlace(any(PlaceCreateRequestDTO.class), any(UUID.class)))
                .thenThrow(new IllegalStateException("Secret error"));

        mockMvc.perform(post("/places")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_PLACE_REQUEST)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(content().string(not(containsString("Secret error"))));
    }

    @Test
    @DisplayName("createPlace: malformed JSON -> 400 INVALID_REQUEST_BODY and the service is not called")
    void createPlace_whenMalformedJson_returns400() throws Exception {

        mockMvc.perform(post("/places")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":asdfdsafdsa,
                                """)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"));

        verify(placeService, never()).createPlace(any(PlaceCreateRequestDTO.class), any(UUID.class));
    }

    @Test
    @DisplayName("createPlace: no token -> 401 and the service is not called")
    void createPlace_whenNoTokenPassed_returns401() throws Exception {

        mockMvc.perform(post("/places")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_PLACE_REQUEST))
                .andExpect(status().isUnauthorized());

        verify(placeService, never()).createPlace(any(PlaceCreateRequestDTO.class), any(UUID.class));
    }

    static Stream<Arguments> invalidNames() {
        return Stream.of(
                Arguments.of("name missing", "{}"),
                Arguments.of("name is null",
                        """
                                { "name": null }
                                """),
                Arguments.of("name is blank",
                        """
                                { "name": "   " }
                                """),
                Arguments.of("name has 2 characters",
                        """
                                { "name": "ab" }
                                """),
                Arguments.of("name has 256 characters",
                        """
                                { "name": "%s" }
                                """.formatted("a".repeat(256))),
                Arguments.of("name has 2 characters after trimming",
                        """
                                { "name": "  ab  " }
                                """)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidNames")
    @DisplayName("createPlace: invalid name -> 400 VALIDATION_FAILED on name and the service is not called")
    void createPlace_whenNameInvalid_returns400(String label, String body) throws Exception {

        mockMvc.perform(post("/places")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.name").exists());

        verify(placeService, never()).createPlace(any(), any());
    }

    @ParameterizedTest(name = "name with {0} characters")
    @ValueSource(ints = {3, 255})
    @DisplayName("createPlace: name at the length limits -> 201 and the service gets the exact name")
    void createPlace_whenNameLengthAtLimit_returns201(int length) throws Exception {

        String name = "a".repeat(length);
        String body = """
                { "name": "%s" }
                """.formatted(name);

        when(placeService.createPlace(any(PlaceCreateRequestDTO.class), any(UUID.class)))
                .thenReturn(new PlaceResponseDTO(PLACE_ID.toString(), name, INVITE_CODE));

        mockMvc.perform(post("/places")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isCreated());

        verify(placeService).createPlace(new PlaceCreateRequestDTO(name), USER_ID);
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
                new UserTaskDTO(USER_ID.toString(), "user"));

        when(taskService.updateAssignee(any(TaskUpdateAssigneeDTO.class), any(UUID.class), any(Long.class), any(UUID.class)))
                .thenReturn(res);

        mockMvc.perform(put("/places/{placeId}/tasks/{taskId}/assignee", PLACE_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_ASSIGNEE_REQUEST.formatted(USER_ID))
                        .with(jwt().jwt(j -> j.subject(ADMIN_ID.toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedTo.id").value(USER_ID.toString()));

        verify(taskService).updateAssignee(taskUpdateAssigneeDTO, PLACE_ID, TASK_ID, ADMIN_ID);
    }

    @Test
    @DisplayName("updateAssignee: no token -> 401 and the service is not called")
    void updateTaskAssignee_whenNoToken_returns401() throws Exception {

        mockMvc.perform(put("/places/{placeId}/tasks/{taskId}/assignee", PLACE_ID, TASK_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_ASSIGNEE_REQUEST.formatted(USER_ID)))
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
                        .content(UPDATE_ASSIGNEE_REQUEST.formatted(USER_ID))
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
                        .content(UPDATE_ASSIGNEE_REQUEST.formatted(USER_ID))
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
}
