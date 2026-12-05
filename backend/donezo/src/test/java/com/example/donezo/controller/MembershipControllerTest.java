package com.example.donezo.controller;

import com.example.donezo.config.SecurityConfig;
import com.example.donezo.dto.MembershipCreateRequestDTO;
import com.example.donezo.dto.MembershipCreateResponseDTO;
import com.example.donezo.exception.DonezoException;
import com.example.donezo.exception.enums.DonezoError;
import com.example.donezo.service.MembershipService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(value = MembershipController.class)
@Import(SecurityConfig.class)
public class MembershipControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private MembershipService membershipService;

    private static final String PLACE_NAME = "Casa";
    private static final UUID PLACE_ID = UUID.fromString("21111111-1111-1111-1111-111111111111");
    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String INVITE_CODE = "PASSLEBE";
    private static final String CREATE_MEMBERSHIP_REQUEST = """
            {
            "inviteCode": "%s"
            }
            """.formatted(INVITE_CODE);

    private MembershipCreateRequestDTO createRequest;
    private MembershipCreateResponseDTO createResponse;

    @BeforeEach
    void setUp() {
        createResponse = new MembershipCreateResponseDTO(PLACE_ID.toString(), PLACE_NAME);
        createRequest = new MembershipCreateRequestDTO(INVITE_CODE);
    }

    @Test
    @DisplayName("createMembership: valid request with token -> 201 with the place id and name, and the service gets the user id from the token")
    void createMembership_whenValidRequestAndToken_returns201AndPlaceNameAndId() throws Exception {

        when(membershipService.createMembership(any(MembershipCreateRequestDTO.class), any(UUID.class)))
                .thenReturn(createResponse);

        mockMvc.perform(post("/memberships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_MEMBERSHIP_REQUEST)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.placeName").value(PLACE_NAME))
                .andExpect(jsonPath("$.placeId").value(PLACE_ID.toString()));

        verify(membershipService).createMembership(createRequest, USER_ID);
    }

    @Test
    @DisplayName("createMembership: no token -> 401 and the service is not called")
    void createMembership_whenNoToken_returns401() throws Exception {

        mockMvc.perform(post("/memberships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_MEMBERSHIP_REQUEST))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(membershipService);
    }

    @Test
    @DisplayName("createMembership: user from the token not found -> 401 AUTH_USER_NOT_FOUND")
    void createMembership_whenUserFromTokenNotFound_returns401() throws Exception {

        when(membershipService.createMembership(any(MembershipCreateRequestDTO.class), any(UUID.class)))
                .thenThrow(new DonezoException(DonezoError.AUTH_USER_NOT_FOUND));

        mockMvc.perform(post("/memberships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_MEMBERSHIP_REQUEST)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_USER_NOT_FOUND"));

        verify(membershipService).createMembership(createRequest, USER_ID);
    }

    @Test
    @DisplayName("createMembership: no place has the code -> 400 MEMBERSHIP_INVALID_INVITE_CODE")
    void createMembership_whenNoPlaceHasCode_returns400() throws Exception {

        when(membershipService.createMembership(any(MembershipCreateRequestDTO.class), any(UUID.class)))
                .thenThrow(new DonezoException(DonezoError.MEMBERSHIP_INVALID_INVITE_CODE));

        mockMvc.perform(post("/memberships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_MEMBERSHIP_REQUEST)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MEMBERSHIP_INVALID_INVITE_CODE"));

        verify(membershipService).createMembership(createRequest, USER_ID);
    }

    @Test
    @DisplayName("createMembership: user already a member of the place -> 409 MEMBERSHIP_USER_IS_ALREADY_A_MEMBER")
    void createMembership_whenUserAlreadyMemberOfPlace_returns409() throws Exception {

        when(membershipService.createMembership(any(MembershipCreateRequestDTO.class), any(UUID.class)))
                .thenThrow(new DonezoException(DonezoError.MEMBERSHIP_USER_IS_ALREADY_A_MEMBER));

        mockMvc.perform(post("/memberships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_MEMBERSHIP_REQUEST)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBERSHIP_USER_IS_ALREADY_A_MEMBER"));

        verify(membershipService).createMembership(createRequest, USER_ID);
    }

    @Test
    @DisplayName("createMembership: malformed JSON -> 400 INVALID_REQUEST_BODY and the service is not called")
    void createMembership_whenMalformedJson_returns400() throws Exception {

        mockMvc.perform(post("/memberships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inviteCode: "%"
                                """)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"));

        verifyNoInteractions(membershipService);
    }

    static Stream<Arguments> normalizeInput() {
        return Stream.of(
                Arguments.of(
                        "Invite code is lowercase",
                        """
                                { "inviteCode": "passlebe" }
                                """
                ),

                Arguments.of(
                        "Invite code has surrounding spaces",
                        """
                                { "inviteCode": "  PASSLEBE   " }
                                """
                ),

                Arguments.of(
                        "Invite code is lowercase and has surrounding spaces",
                        """
                                { "inviteCode": "   passlebe     " }
                                """
                )
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("normalizeInput")
    @DisplayName("createMembership: code needs normalizing -> 201 and the service gets the trimmed, uppercased code")
    void createMembership_whenInputIsNormalized_returns201(String message, String body) throws Exception {

        //given
        when(membershipService.createMembership(any(MembershipCreateRequestDTO.class), any(UUID.class)))
                .thenReturn(createResponse);

        //when + then
        mockMvc.perform(post("/memberships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isCreated());

        // then: make sure invite code is normalized before being passed to the service
        verify(membershipService).createMembership(createRequest, USER_ID);
    }

    static Stream<Arguments> invalidInput() {
        return Stream.of(
                Arguments.of(
                        "Invite code is missing",
                        "{}"),

                Arguments.of(
                        "Invite code is null",
                        """
                                { "inviteCode": null }
                                """),

                Arguments.of(
                        "Invite code is blank",
                        """
                                { "inviteCode": "   " }
                                """),

                Arguments.of(
                        "Invite code has 7 characters",
                        """
                                { "inviteCode": "PASSLBE" }
                                """),

                Arguments.of(
                        "Invite code has 9 characters",
                        """
                                { "inviteCode": "PASSLBEBE" }
                                """),

                Arguments.of(
                        "Invite code has a '0' character",
                        """
                                { "inviteCode": "0ASDWERF" }
                                """),

                Arguments.of(
                        "Invite code has a '1' character",
                        """
                                { "inviteCode": "1ASDWERF" }
                                """),

                Arguments.of(
                        "Invite code has an 'I' character",
                        """
                                { "inviteCode": "PASIWERF" }
                                """),

                Arguments.of(
                        "Invite code has an 'O' character",
                        """
                                { "inviteCode": "OASDWERF" }
                                """),

                Arguments.of(
                        "Invite code has a lowercase 'i'",
                        """
                                { "inviteCode": "iASDWERF" }
                                """),

                Arguments.of(
                        "Invite code has a lowercase 'o'",
                        """
                                { "inviteCode": "oASDWERF" }
                                """),

                Arguments.of(
                        "Invite code has a dash",
                        """
                                { "inviteCode": "FASD-ERF" }
                                """),

                Arguments.of(
                        "Invite code has a blank space in between",
                        """
                                { "inviteCode": "JASD ERF" }
                                """)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidInput")
    @DisplayName("createMembership: invalid invite code -> 400 VALIDATION_FAILED on inviteCode and the service is not called")
    void createMembership_whenInvalidInput_returns400(String message, String body) throws Exception {

        //when + then
        mockMvc.perform(post("/memberships")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(jwt().jwt(j -> j.subject(USER_ID.toString()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.inviteCode").exists());

        //then: membership service never runs
        verifyNoInteractions(membershipService);
    }
}
