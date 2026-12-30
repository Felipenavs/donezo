package com.example.donezo.service;

import com.example.donezo.dto.MembershipCreateRequestDTO;
import com.example.donezo.dto.MembershipCreateResponseDTO;
import com.example.donezo.dto.PlaceWithRoleDTO;

import java.util.List;
import java.util.UUID;

public interface MembershipService {
    MembershipCreateResponseDTO createMembership(MembershipCreateRequestDTO request, UUID userId);
    List<PlaceWithRoleDTO> getPlacesWithRole(UUID userId);
}
