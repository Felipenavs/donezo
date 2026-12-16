package com.example.donezo.controller;

import com.example.donezo.dto.*;
import com.example.donezo.service.PlaceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/places")
@RequiredArgsConstructor
public class PlaceController {

    private final PlaceService placeService;

    @PostMapping()
    public ResponseEntity<PlaceResponseDTO> createPlace(@RequestBody @Valid PlaceCreateRequestDTO request,
                                                        @AuthenticationPrincipal Jwt jwt) {

        UUID userId = UUID.fromString(jwt.getSubject());
        PlaceResponseDTO res = placeService.createPlace(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }
}
