package com.example.donezo.service.impl;

import com.example.donezo.dto.MembershipCreateRequestDTO;
import com.example.donezo.dto.MembershipCreateResponseDTO;
import com.example.donezo.dto.PlaceWithRoleDTO;
import com.example.donezo.entity.Membership;
import com.example.donezo.entity.DonezoUser;
import com.example.donezo.entity.Place;
import com.example.donezo.entity.enums.MembershipRole;
import com.example.donezo.exception.DonezoException;
import com.example.donezo.exception.enums.DonezoError;
import com.example.donezo.mapper.PlaceMapper;
import com.example.donezo.repository.DonezoUserRepository;
import com.example.donezo.repository.MembershipRepository;
import com.example.donezo.repository.PlaceRepository;
import com.example.donezo.service.MembershipService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MembershipServiceImpl implements MembershipService {

    private final MembershipRepository membershipRepository;
    private final DonezoUserRepository userRepository;
    private final PlaceRepository placeRepository;

    @Override
    @Transactional
    public MembershipCreateResponseDTO createMembership(MembershipCreateRequestDTO request, UUID userId) {

        //make sure user still exists
        DonezoUser user = userRepository.findById(userId)
                .orElseThrow(()-> new DonezoException(DonezoError.AUTH_USER_NOT_FOUND));

        //make sure the invite code maps to a place
        Place place = placeRepository.findByInviteCode(request.inviteCode())
                .orElseThrow(() -> new DonezoException(DonezoError.MEMBERSHIP_INVALID_INVITE_CODE));

        //make sure user isn't a member already
        if(membershipRepository.existsByUserIdAndPlaceId(user.getId(), place.getId())){
            throw new DonezoException(DonezoError.MEMBERSHIP_USER_IS_ALREADY_A_MEMBER);
        }

        Membership membership = Membership.createMembership(place, user, MembershipRole.MEMBER);

        try{
             membership = membershipRepository.saveAndFlush(membership);

        }catch (DataIntegrityViolationException e){
            throw new DonezoException(DonezoError.MEMBERSHIP_USER_IS_ALREADY_A_MEMBER, e);
        }

        return new MembershipCreateResponseDTO(place.getId().toString(), place.getName());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlaceWithRoleDTO> getPlacesWithRole(UUID userId) {
        List<Membership> memberships = membershipRepository.findAllWithPlaceByUserIdOrderByPlaceNameAscPlaceIdAsc(userId);

        return memberships
                .stream()
                .map(PlaceMapper::fromMembershipToPlaceWithRoleDTO)
                .toList();
    }
}
