package com.example.donezo.controller;

import com.example.donezo.config.SecurityConfig;
import com.example.donezo.dto.PlaceCreateRequestDTO;
import com.example.donezo.dto.PlaceResponseDTO;
import com.example.donezo.exception.DonezoException;
import com.example.donezo.exception.enums.DonezoError;
import com.example.donezo.service.PlaceService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    private static final UUID USER_ID = UUID.fromString("41111111-1111-1111-1111-111111111111");
    private static final UUID PLACE_ID = UUID.fromString("31111111-1111-1111-1111-111111111111");
    private static final String PLACE_NAME = "Casa";
    private static final String INVITE_CODE = "GOODCODE";

    private static final String CREATE_PLACE_REQUEST = """
            {
            "name": "Casa"
            }
            """;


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

}
