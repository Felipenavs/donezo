package com.example.donezo.service;

import com.example.donezo.dto.MembershipCreateRequestDTO;
import com.example.donezo.dto.MembershipCreateResponseDTO;

import java.util.UUID;

public interface MembershipService {
    MembershipCreateResponseDTO createMembership(MembershipCreateRequestDTO request, UUID userId);
}
