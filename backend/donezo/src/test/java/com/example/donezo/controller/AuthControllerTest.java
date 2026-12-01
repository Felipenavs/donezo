package com.example.donezo.controller;


import com.example.donezo.config.SecurityConfig;
import com.example.donezo.dto.AuthResponseDTO;
import com.example.donezo.dto.LoginRequestDTO;
import com.example.donezo.dto.RegisterRequestDTO;
import com.example.donezo.exception.DonezoException;
import com.example.donezo.exception.enums.DonezoError;
import com.example.donezo.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private AuthService authService;

    private static final String REGISTER_REQUEST = """
            {
            "email": "test@email.com",
            "username": "bob",
            "password": "secret123"
            }
            """;

    private static final String REGISTER_INVALID_EMAIL_REQUEST = """
            {
            "email": "NOT A VALID EMAIL",
            "username": "bob",
            "password": "secret123"
            }
            """;

    private static final String LOGIN_REQUEST = """
            {
            "username": "bob",
            "password": "secret123"
            }
            """;

    private static final String LOGIN_BROKEN_BODY_REQUEST = """
            {
            "username": "bob
            "password": "secret123"
            }
            """;

    private static final String REGISTER_UNNORMALIZED_REQUEST = """
            {
            "email": "teSt@emAil.com  ",
            "username": "  BoB ",
            "password": "secret123"
            }
            """;


    @Test
    @DisplayName("register: valid request -> 201 with the access token, token type and expiry")
    void register_success_returnsAuthResponseDTO() throws Exception {

        //given
        AuthResponseDTO res = new AuthResponseDTO("token", "Bearer", 3600);
        when(authService.register(any(RegisterRequestDTO.class))).thenReturn(res);

        //when + then
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTER_REQUEST))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenType").value(res.tokenType()))
                .andExpect(jsonPath("$.accessToken").value(res.accessToken()))
                .andExpect(jsonPath("$.expiresIn").value(res.expiresIn()));
    }

    @Test
    @DisplayName("register: username and email with capitals -> service receives them normalized")
    void register_whenInputHasSpacesAndCapitals_serviceReceivesNormalizedValues() throws Exception {

        // when
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTER_UNNORMALIZED_REQUEST))
                .andExpect(status().isCreated());

        // then
        ArgumentCaptor<RegisterRequestDTO> captor = ArgumentCaptor.forClass(RegisterRequestDTO.class);
        verify(authService).register(captor.capture());
        RegisterRequestDTO received = captor.getValue();
        assertThat(received.username()).isEqualTo("bob");
        assertThat(received.email()).isEqualTo("test@email.com");
    }

    @Test
    @DisplayName("register: invalid email -> 400 VALIDATION_FAILED with errors.email, service not called")
    void register_whenEmailIsInvalid_returnsValidationFailed() throws Exception {

        // when + then
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTER_INVALID_EMAIL_REQUEST))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.email").exists());
        verify(authService, never()).register(any());
    }


    @Test
    @DisplayName("register: username taken -> 409 AUTH_USERNAME_ALREADY_TAKEN")
    void register_whenUsernameIsTaken_returnsUsernameAlreadyTaken() throws Exception {

        //given
        when(authService.register(any(RegisterRequestDTO.class)))
                .thenThrow(new DonezoException(DonezoError.AUTH_USERNAME_ALREADY_TAKEN));

        //when + then
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTER_REQUEST))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("AUTH_USERNAME_ALREADY_TAKEN"));
    }

    @Test
    @DisplayName("login: invalid credentials -> 401 AUTH_INVALID_LOGIN_CREDENTIALS")
    void login_whenCredentialsAreInvalid_returnsInvalidCredentials() throws Exception {

        //given
        when(authService.login(any(LoginRequestDTO.class)))
                .thenThrow(new DonezoException(DonezoError.AUTH_INVALID_LOGIN_CREDENTIALS));

        //when + then
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LOGIN_REQUEST))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_LOGIN_CREDENTIALS"));
    }

    @Test
    @DisplayName("login: malformed JSON body -> 400 INVALID_REQUEST_BODY, service not called")
    void login_whenInvalidRequestBody_returnsInvalidRequestBody() throws Exception {

        // when + then
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LOGIN_BROKEN_BODY_REQUEST))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST_BODY"));

        verify(authService, never()).login(any());

    }

    @Test
    @DisplayName("login: unexpected error in the service -> 500 INTERNAL_SERVER_ERROR")
    void login_whenServerErrorHappen_returnsInternalServerError() throws Exception {

        // given
        when(authService.login(any(LoginRequestDTO.class))).thenThrow(new RuntimeException("Secret error"));

        // when + then
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LOGIN_REQUEST))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(content().string(not(containsString("Secret error"))));

    }


}

