package com.example.donezo.service.impl;

import com.example.donezo.dto.PlaceCreateRequestDTO;
import com.example.donezo.dto.PlaceResponseDTO;
import com.example.donezo.entity.DonezoMembership;
import com.example.donezo.entity.DonezoUser;
import com.example.donezo.entity.Place;
import com.example.donezo.entity.enums.DonezoMembershipRole;
import com.example.donezo.exception.DonezoException;
import com.example.donezo.exception.enums.DonezoError;
import com.example.donezo.repository.DonezoMembershipRepository;
import com.example.donezo.repository.DonezoUserRepository;
import com.example.donezo.repository.PlaceRepository;
import com.example.donezo.util.InviteCodeGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PlaceServiceImplTest {

    @Mock
    private PlaceRepository placeRepository;
    @Mock
    private DonezoMembershipRepository membershipRepository;
    @Mock
    private DonezoUserRepository userRepository;
    @Mock
    private InviteCodeGenerator inviteCodeGenerator;

    @InjectMocks
    private PlaceServiceImpl placeService;

    private static final int MAX_NUMBER_OF_TRIES = 5;

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PLACE_ID = UUID.fromString("21111111-1111-1111-1111-111111111111");

    private static final String HASHED_PASSWORD = "hashed-secretpass123";
    private static final String USERNAME = "bob";
    private static final String EMAIL = "bob@email.com";

    private static final String PLACE_NAME = "Casa";
    private static final String INVITE_CODE = "GOODCODE";
    private static final String CODE_TAKEN = "CODETKEN";


    private PlaceCreateRequestDTO request;
    private DonezoUser user;

    @Captor
    private ArgumentCaptor<Place> placeCaptor;

    @Captor
    private ArgumentCaptor<DonezoMembership> membershipCaptor;

    @BeforeEach
    void setUp() {
        request = new PlaceCreateRequestDTO(PLACE_NAME);

        user = new DonezoUser();
        user.setUsername(USERNAME);
        user.setEmail(EMAIL);
        user.setPasswordHash(HASHED_PASSWORD);
    }


    @Test
    void createPlace_whenValid_savesPlaceAndAdminMembership() {

        //given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(membershipRepository.isUserMemberOfPlaceWithSameName(PLACE_NAME, USER_ID)).thenReturn(false);
        when(inviteCodeGenerator.generateCode()).thenReturn(INVITE_CODE);
        when(placeRepository.existsByInviteCode(INVITE_CODE)).thenReturn(false);

        when(placeRepository.save(any(Place.class))).thenAnswer(i -> {
            Place p = i.getArgument(0);
            ReflectionTestUtils.setField(p, "id", PLACE_ID);
            return p;
        });

        //when
        PlaceResponseDTO res = placeService.createPlace(request, USER_ID);

        // then: the place was saved with the requested name and the generated code
        verify(placeRepository).save(placeCaptor.capture());
        Place savedPlace = placeCaptor.getValue();
        assertThat(savedPlace.getName()).isEqualTo(PLACE_NAME);
        assertThat(savedPlace.getInviteCode()).isEqualTo(INVITE_CODE);

        // then: the creator became the place's admin
        verify(membershipRepository).save(membershipCaptor.capture());
        DonezoMembership savedMembership = membershipCaptor.getValue();
        assertThat(savedMembership.getUser()).isSameAs(user);
        assertThat(savedMembership.getRole()).isEqualTo(DonezoMembershipRole.ADMIN);
        assertThat(savedMembership.getPlace()).isSameAs(savedPlace);

        // then: the response describes the saved place
        assertThat(res.id()).isEqualTo(PLACE_ID.toString());
        assertThat(res.name()).isEqualTo(PLACE_NAME);
        assertThat(res.inviteCode()).isEqualTo(INVITE_CODE);
    }


    @Test
    void createPlace_whenNoUserFound_throwsAuthUserNotFound() {
        //given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        //when
        var ex = assertThrows(DonezoException.class, () -> placeService.createPlace(request, USER_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.AUTH_USER_NOT_FOUND);
        verify(placeRepository, never()).save(any());
        verify(membershipRepository, never()).save(any());
        verify(inviteCodeGenerator, never()).generateCode();
    }

    @Test
    void createPlace_whenUserHasPlaceWithSameName_throwsPlaceNameAlreadyInUse() {

        //given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(membershipRepository.isUserMemberOfPlaceWithSameName(PLACE_NAME, USER_ID)).thenReturn(true);

        //when
        var ex = assertThrows(DonezoException.class, () -> placeService.createPlace(request, USER_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.PLACE_NAME_AND_USER_COMBINATION_ALREADY_IN_USE);
        verify(placeRepository, never()).save(any());
        verify(membershipRepository, never()).save(any());
        verify(inviteCodeGenerator, never()).generateCode();
    }


    @Test
    void createPlace_whenFirstCodeIsTaken_retriesAndUsesNextCode(){
        //given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(membershipRepository.isUserMemberOfPlaceWithSameName(PLACE_NAME, USER_ID)).thenReturn(false);
        when(inviteCodeGenerator.generateCode()).thenReturn(CODE_TAKEN, INVITE_CODE);
        when(placeRepository.existsByInviteCode(CODE_TAKEN)).thenReturn(true);
        when(placeRepository.existsByInviteCode(INVITE_CODE)).thenReturn(false);
        when(placeRepository.save(any(Place.class))).thenAnswer(i -> {
            Place p = i.getArgument(0);
            ReflectionTestUtils.setField(p, "id", PLACE_ID);
            return p;
        });

        //when
        PlaceResponseDTO res = placeService.createPlace(request, USER_ID);

        //then: verify the right code was saved
        assertThat(res.inviteCode()).isEqualTo(INVITE_CODE);

        //then: code generator invoked twice
        verify(inviteCodeGenerator, times(2)).generateCode();
        verify(placeRepository, times(2)).existsByInviteCode(anyString());
    }

    @Test
    void createPlace_whenFifthCodeIsFree_savesPlace(){
        //given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(membershipRepository.isUserMemberOfPlaceWithSameName(PLACE_NAME, USER_ID)).thenReturn(false);
        when(inviteCodeGenerator.generateCode()).thenReturn(CODE_TAKEN, CODE_TAKEN, CODE_TAKEN, CODE_TAKEN ,INVITE_CODE);
        when(placeRepository.existsByInviteCode(CODE_TAKEN)).thenReturn(true);
        when(placeRepository.existsByInviteCode(INVITE_CODE)).thenReturn(false);
        when(placeRepository.save(any(Place.class))).thenAnswer(i -> {
            Place p = i.getArgument(0);
            ReflectionTestUtils.setField(p, "id", PLACE_ID);
            return p;
        });

        //when
        PlaceResponseDTO res = placeService.createPlace(request, USER_ID);

        //then: verify the right code was saved
        assertThat(res.inviteCode()).isEqualTo(INVITE_CODE);

        //then: code generator invoked max number of times
        verify(inviteCodeGenerator, times(MAX_NUMBER_OF_TRIES)).generateCode();
        verify(placeRepository, times(MAX_NUMBER_OF_TRIES)).existsByInviteCode(anyString());

    }

    @Test
    void createPlace_whenAllCodesAreTaken_throwsIllegalStateException() {

        //given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(membershipRepository.isUserMemberOfPlaceWithSameName(PLACE_NAME, USER_ID)).thenReturn(false);
        when(placeRepository.existsByInviteCode(INVITE_CODE)).thenReturn(true);
        when(inviteCodeGenerator.generateCode()).thenReturn(INVITE_CODE);

        //when
        var ex = assertThrows(IllegalStateException.class, () -> placeService.createPlace(request, USER_ID));

        //then
        assertThat(ex.getMessage()).isEqualTo("Could not generate a unique invite code after " + MAX_NUMBER_OF_TRIES + " tries");
        verify(inviteCodeGenerator, times(MAX_NUMBER_OF_TRIES)).generateCode();
        verify(placeRepository, never()).save(any());
        verify(membershipRepository, never()).save(any());
    }
}

