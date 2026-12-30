package com.example.donezo.controller;

import com.example.donezo.dto.MembershipCreateRequestDTO;
import com.example.donezo.dto.MembershipCreateResponseDTO;
import com.example.donezo.dto.PlaceWithRoleDTO;
import com.example.donezo.service.MembershipService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/memberships")
@RequiredArgsConstructor
public class MembershipController {

    private final MembershipService membershipService;

    @PostMapping()
    public ResponseEntity<MembershipCreateResponseDTO> createMembership(@Valid @RequestBody MembershipCreateRequestDTO request,
                                                                        @AuthenticationPrincipal Jwt jwt) {

        UUID userId = UUID.fromString(jwt.getSubject());
        MembershipCreateResponseDTO res = membershipService.createMembership(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);

    }

    @GetMapping()
    public ResponseEntity<List<PlaceWithRoleDTO>> getPlacesWithRole(@AuthenticationPrincipal Jwt jwt){

        UUID userId = UUID.fromString(jwt.getSubject());
        List<PlaceWithRoleDTO> places = membershipService.getPlacesWithRole(userId);
        return ResponseEntity.ok(places);
    }

}
