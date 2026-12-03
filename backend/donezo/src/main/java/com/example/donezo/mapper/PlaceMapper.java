package com.example.donezo.mapper;

import com.example.donezo.dto.PlaceResponseDTO;
import com.example.donezo.entity.Place;

public class PlaceMapper {

    public static PlaceResponseDTO fromEntityToDTO(Place place){

        return new PlaceResponseDTO(
                place.getId().toString(),
                place.getName(),
                place.getInviteCode());
    }

}
