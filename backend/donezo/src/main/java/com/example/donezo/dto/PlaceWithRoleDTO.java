package com.example.donezo.dto;

import com.example.donezo.entity.enums.MembershipRole;

import java.util.UUID;

public record PlaceWithRoleDTO(
        UUID id,
        String name,
        MembershipRole userRole
) {
}
