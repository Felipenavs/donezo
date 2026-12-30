package com.example.donezo.service.impl;

import com.example.donezo.dto.MembershipCreateRequestDTO;
import com.example.donezo.dto.PlaceWithRoleDTO;
import com.example.donezo.entity.DonezoUser;
import com.example.donezo.entity.Membership;
import com.example.donezo.entity.Place;
import com.example.donezo.entity.enums.MembershipRole;
import com.example.donezo.exception.DonezoException;
import com.example.donezo.exception.enums.DonezoError;
import com.example.donezo.repository.DonezoUserRepository;
import com.example.donezo.repository.MembershipRepository;
import com.example.donezo.repository.PlaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class MembershipServiceImplTest {

    @Mock
    private MembershipRepository membershipRepository;

    @Mock
    private DonezoUserRepository userRepository;

    @Mock
    private PlaceRepository placeRepository;

    @InjectMocks
    private MembershipServiceImpl membershipService;

    private static final String PLACE_NAME = "Casa";
    private static final UUID PLACE_ID = UUID.fromString("21111111-1111-1111-1111-111111111111");
    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String INVITE_CODE = "GOODCODE";

    private DonezoUser user;
    private Place place;
    private MembershipCreateRequestDTO createRequest;

    @BeforeEach
    void setUp() {

        user = new DonezoUser();
        user.setPasswordHash("password-hashed");
        user.setUsername("username");
        user.setEmail("email");
        ReflectionTestUtils.setField(user, "id", USER_ID);

        place = new Place();
        place.setName(PLACE_NAME);
        place.setInviteCode(INVITE_CODE);
        ReflectionTestUtils.setField(place, "id", PLACE_ID);

        createRequest = new MembershipCreateRequestDTO(INVITE_CODE);
    }

    @Test
    @DisplayName("createMembership: valid code and user not a member -> saves a MEMBER membership and returns the place id and name")
    void createMembership_whenCodeValidAndUserNotMember_savesMemberMembership() {

        //given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(placeRepository.findByInviteCode(INVITE_CODE)).thenReturn(Optional.of(place));
        when(membershipRepository.existsByUserIdAndPlaceId(USER_ID, PLACE_ID)).thenReturn(false);

        //when
        var res = membershipService.createMembership(createRequest, USER_ID);

        //then:
        ArgumentCaptor<Membership> captor = ArgumentCaptor.forClass(Membership.class);
        verify(membershipRepository).saveAndFlush(captor.capture());
        Membership membership = captor.getValue();
        assertThat(membership.getPlace()).isSameAs(place);
        assertThat(membership.getUser()).isSameAs(user);
        assertThat(membership.getRole()).isEqualTo(MembershipRole.MEMBER);

        // then: place id and name are returned
        assertThat(res.placeName()).isEqualTo(PLACE_NAME);
        assertThat(res.placeId()).isEqualTo(PLACE_ID.toString());
    }

    @Test
    @DisplayName("createMembership: user not found -> AUTH_USER_NOT_FOUND and no place or membership lookups")
    void createMembership_whenUserNotFound_throwsAuthUserNotFound() {

        //given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        //when
        var ex = assertThrows(DonezoException.class, () -> membershipService.createMembership(createRequest, USER_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.AUTH_USER_NOT_FOUND);
        verifyNoInteractions(placeRepository, membershipRepository);
    }

    @Test
    @DisplayName("createMembership: no place with that code -> MEMBERSHIP_INVALID_INVITE_CODE and nothing saved")
    void createMembership_whenInviteCodeIsInvalid_throwsInvalidCode() {
        //given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(placeRepository.findByInviteCode(INVITE_CODE)).thenReturn(Optional.empty());

        //when
        var ex = assertThrows(DonezoException.class, () -> membershipService.createMembership(createRequest, USER_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_INVALID_INVITE_CODE);
        verifyNoInteractions(membershipRepository);
    }

    @Test
    @DisplayName("createMembership: user already a member -> MEMBERSHIP_USER_IS_ALREADY_A_MEMBER and nothing saved")
    void createMembership_whenUserIsAlreadyMember_throwsUserAlreadyMember() {
        //given
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(placeRepository.findByInviteCode(INVITE_CODE)).thenReturn(Optional.of(place));
        when(membershipRepository.existsByUserIdAndPlaceId(USER_ID, PLACE_ID)).thenReturn(true);

        //when
        var ex = assertThrows(DonezoException.class, () -> membershipService.createMembership(createRequest, USER_ID));

        //then
        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_USER_IS_ALREADY_A_MEMBER);
        verify(membershipRepository, never()).saveAndFlush(any(Membership.class));
    }

    @Test
    @DisplayName("createMembership: insert hits the unique constraint -> MEMBERSHIP_USER_IS_ALREADY_A_MEMBER with the database error as the cause")
    void createMembership_whenSaveHitsUniqueConstraint_throwsUserAlreadyMember() {
        //given
        var dbError = new DataIntegrityViolationException("duplicate key exception");
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(placeRepository.findByInviteCode(INVITE_CODE)).thenReturn(Optional.of(place));
        when(membershipRepository.existsByUserIdAndPlaceId(USER_ID, PLACE_ID)).thenReturn(false);
        when(membershipRepository.saveAndFlush(any(Membership.class))).thenThrow(dbError);

        //when
        var ex = assertThrows(DonezoException.class, () -> membershipService.createMembership(createRequest, USER_ID));

        //then
        assertThat(ex.getCause()).isSameAs(dbError);
        assertThat(ex.getError()).isEqualTo(DonezoError.MEMBERSHIP_USER_IS_ALREADY_A_MEMBER);
        verify(membershipRepository).saveAndFlush(any(Membership.class));
    }

    @Test
    @DisplayName("getPlacesWithRole: user belongs to no places -> returns an empty list")
    void getPlacesWithRole_whenUserNotAMemberOfAnyPlace_returnsEmptyList(){
        //given
        when(membershipRepository.findAllWithPlaceByUserIdOrderByPlaceNameAscPlaceIdAsc(USER_ID))
                .thenReturn(List.of());

        //when
        List<PlaceWithRoleDTO> res = membershipService.getPlacesWithRole(USER_ID);

        //then
        assertThat(res).isEmpty();
    }

    @Test
    @DisplayName("getPlacesWithRole: user belongs to two places -> returns each place's id, name and the user's role, in the repository's order")
    void getPlacesWithRole_whenUserIsMemberOfPlaces_returnsPlacesWithRole(){
        //given
        final String place2Name = "CASA2";
        final UUID place2Id = UUID.fromString("31111111-1111-1111-1111-111111111111");
        Place place2 = new Place();
        place2.setName(place2Name);
        ReflectionTestUtils.setField(place2, "id", place2Id);
        Membership m1 = Membership.createMembership(place,user, MembershipRole.MEMBER);
        Membership m2 = Membership.createMembership(place2, user, MembershipRole.ADMIN);

        when(membershipRepository.findAllWithPlaceByUserIdOrderByPlaceNameAscPlaceIdAsc(USER_ID))
                .thenReturn(List.of(m1, m2));

        //when
        List<PlaceWithRoleDTO> res = membershipService.getPlacesWithRole(USER_ID);

        //then
        assertThat(res).hasSize(2);
        assertThat(res.getFirst().id()).isEqualTo(PLACE_ID);
        assertThat(res.getFirst().name()).isEqualTo(PLACE_NAME);
        assertThat(res.getFirst().userRole()).isEqualTo(MembershipRole.MEMBER);
        assertThat(res.get(1).id()).isEqualTo(place2Id);
        assertThat(res.get(1).name()).isEqualTo(place2Name);
        assertThat(res.get(1).userRole()).isEqualTo(MembershipRole.ADMIN);
    }
}
