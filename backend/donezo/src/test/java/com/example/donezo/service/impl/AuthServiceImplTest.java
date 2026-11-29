package com.example.donezo.service.impl;


import com.example.donezo.dto.AuthResponseDTO;
import com.example.donezo.dto.LoginRequestDTO;
import com.example.donezo.dto.RegisterRequestDTO;
import com.example.donezo.entity.DonezoUser;
import com.example.donezo.exception.DonezoException;
import com.example.donezo.exception.enums.DonezoError;
import com.example.donezo.repository.DonezoUserRepository;
import com.example.donezo.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private DonezoUserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    private RegisterRequestDTO registerRequest;
    private LoginRequestDTO loginRequest;
    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String HASHED_PASSWORD = "hashed-secretpass123";

    @Captor
    private ArgumentCaptor<DonezoUser> userCaptor;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequestDTO("test@email.com", "bob", "secretpass123");
        loginRequest = new LoginRequestDTO("bob", "secretpass123");
    }

    private DonezoUser storedUser() {
        DonezoUser user = new DonezoUser();
        user.setUsername("bob");
        user.setEmail("test@email.com");
        user.setPasswordHash(HASHED_PASSWORD);
        ReflectionTestUtils.setField(user, "id", USER_ID);
        return user;
    }

    private Jwt testJwt() {
        Instant issuedAt = Instant.parse("2026-01-01T10:00:00Z");
        return Jwt.withTokenValue("test-token")
                .header("alg", "HS256")
                .subject(USER_ID.toString())
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plusSeconds(3600))
                .build();
    }

    @Test
    @DisplayName("register: username taken -> AUTH_USERNAME_ALREADY_TAKEN and nothing saved in the db")
    void register_whenUsernameIsTaken_throwsAuthUsernameAlreadyTaken() {
        //given
        when(userRepository.existsByUserName(registerRequest.username())).thenReturn(true);

        //when
        var ex = assertThrows(DonezoException.class, () -> authService.register(registerRequest));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.AUTH_USERNAME_ALREADY_TAKEN);
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("register: email taken -> AUTH_EMAIL_ALREADY_TAKEN and nothing saved in the db")
    void register_whenEmailIsTaken_throwsAuthEmailAlreadyTaken() {
        //given
        when(userRepository.existsByEmail(registerRequest.email())).thenReturn(true);

        //when
        var ex = assertThrows(DonezoException.class, () -> authService.register(registerRequest));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.AUTH_EMAIL_ALREADY_TAKEN);
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("register: data race -> AUTH_EMAIL_OR_USERNAME_ALREADY_TAKEN and unique index rejects the insert")
    void register_whenDataRaceToSaveUser_throwsAuthEmailOrUsernameAlreadyTaken() {

        //given
        var dbError = new DataIntegrityViolationException("duplicate key value violates unique constraint");
        when(userRepository.saveAndFlush(any(DonezoUser.class))).thenThrow(dbError);

        //when
        var ex = assertThrows(DonezoException.class, () -> authService.register(registerRequest));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.AUTH_EMAIL_OR_USERNAME_ALREADY_TAKEN);
        assertThat(ex).hasCause(dbError);
        verify(jwtService, never()).generateJwt(any());
    }

    @Test
    @DisplayName("register: success -> saves the user with the hashed password and returns a Bearer token")
    void register_whenUsernameAndEmailAreFree_savesHashedUserAndReturnsToken() {
        // given
        when(passwordEncoder.encode(registerRequest.password())).thenReturn(HASHED_PASSWORD);
        when(userRepository.saveAndFlush(any(DonezoUser.class))).thenAnswer(i -> {
            DonezoUser user = i.getArgument(0);
            ReflectionTestUtils.setField(user, "id", USER_ID);
            return user;
        });
        when(jwtService.generateJwt(USER_ID.toString())).thenReturn(testJwt());

        // when
        AuthResponseDTO response = authService.register(registerRequest);

        // then: what was saved
        verify(userRepository).saveAndFlush(userCaptor.capture());
        DonezoUser saved = userCaptor.getValue();
        assertThat(saved.getUsername()).isEqualTo(registerRequest.username());
        assertThat(saved.getEmail()).isEqualTo(registerRequest.email());
        assertThat(saved.getPasswordHash()).isEqualTo(HASHED_PASSWORD);

        // then: what was returned
        assertThat(response.accessToken()).isEqualTo("test-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600);
    }

    @Test
    @DisplayName("login: username not found -> AUTH_INVALID_LOGIN_CREDENTIALS and jwt doesnt generate a token")
    void login_whenUsernameNotFound_throwsAuthInvalidLoginCredentials() {
        //given
        when(userRepository.findByUserName(loginRequest.username())).thenReturn(Optional.empty());

        //when
        var ex = assertThrows(DonezoException.class, () -> authService.login(loginRequest));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.AUTH_INVALID_LOGIN_CREDENTIALS);
        verify(jwtService, never()).generateJwt(any());
    }

    @Test
    @DisplayName("login: wrong password -> AUTH_INVALID_LOGIN_CREDENTIALS and jwt doesnt generate a token")
    void login_whenWrongPasswordPassed_throwsAuthInvalidLoginCredentials() {
        //given
        when(userRepository.findByUserName(loginRequest.username())).thenReturn(Optional.of(storedUser()));
        when(passwordEncoder.matches(loginRequest.password(), HASHED_PASSWORD)).thenReturn(false);

        //when
        var ex = assertThrows(DonezoException.class, () -> authService.login(loginRequest));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.AUTH_INVALID_LOGIN_CREDENTIALS);
        verify(jwtService, never()).generateJwt(any());
    }

    @Test
    @DisplayName("login: success -> returns a Bearer token for the user's id")
    void login_whenSuccess_returnsToken() {
        //given
        when(userRepository.findByUserName(loginRequest.username())).thenReturn(Optional.of(storedUser()));
        when(passwordEncoder.matches(loginRequest.password(), HASHED_PASSWORD)).thenReturn(true);
        when(jwtService.generateJwt(USER_ID.toString())).thenReturn(testJwt());

        //when
        AuthResponseDTO response = authService.login(loginRequest);

        //then
        assertThat(response.accessToken()).isEqualTo("test-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600);
    }


}
