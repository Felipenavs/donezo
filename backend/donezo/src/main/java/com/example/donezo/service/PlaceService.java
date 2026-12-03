package com.example.donezo.service;

import com.example.donezo.dto.PlaceCreateRequestDTO;
import com.example.donezo.dto.PlaceResponseDTO;

import java.util.UUID;

public interface PlaceService {
    PlaceResponseDTO createPlace(PlaceCreateRequestDTO request, UUID userId);
}
