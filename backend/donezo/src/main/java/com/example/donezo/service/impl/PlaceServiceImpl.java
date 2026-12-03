package com.example.donezo.service.impl;

import com.example.donezo.dto.PlaceCreateRequestDTO;
import com.example.donezo.dto.PlaceResponseDTO;
import com.example.donezo.entity.DonezoMembership;
import com.example.donezo.entity.DonezoUser;
import com.example.donezo.entity.Place;
import com.example.donezo.entity.enums.DonezoMembershipRole;
import com.example.donezo.exception.DonezoException;
import com.example.donezo.exception.enums.DonezoError;
import com.example.donezo.mapper.PlaceMapper;
import com.example.donezo.repository.DonezoMembershipRepository;
import com.example.donezo.repository.DonezoUserRepository;
import com.example.donezo.repository.PlaceRepository;
import com.example.donezo.service.PlaceService;
import com.example.donezo.util.InviteCodeGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PlaceServiceImpl implements PlaceService {

    private final PlaceRepository placeRepository;
    private final DonezoMembershipRepository membershipRepository;
    private final DonezoUserRepository userRepository;
    private final InviteCodeGenerator inviteCodeGenerator;

    private static final int MAX_NUMBER_OF_TRIES = 5;


    @Override
    @Transactional
    public PlaceResponseDTO createPlace(PlaceCreateRequestDTO request, UUID userId) {

        DonezoUser user = userRepository.findById(userId)
                .orElseThrow(() -> new DonezoException(DonezoError.AUTH_USER_NOT_FOUND));

        if(membershipRepository.isUserMemberOfPlaceWithSameName(request.name(), userId))
            throw new DonezoException(DonezoError.PLACE_NAME_AND_USER_COMBINATION_ALREADY_IN_USE);

        Place place = new Place();
        place.setName(request.name());
        place.setInviteCode(generateUniqueInviteCode());

        place = placeRepository.save(place);
        membershipRepository.save(DonezoMembership.createMembership(place, user, DonezoMembershipRole.ADMIN));

        return PlaceMapper.fromEntityToDTO(place);
    }

    private String generateUniqueInviteCode() {

        for(int i =0; i < MAX_NUMBER_OF_TRIES; i++) {
            String code = inviteCodeGenerator.generateCode();
            if(!placeRepository.existsByInviteCode(code))
                return code;
        }

        throw new IllegalStateException("Could not generate a unique invite code after " + MAX_NUMBER_OF_TRIES + " tries");
    }
}
