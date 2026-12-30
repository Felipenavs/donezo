package com.example.donezo.mapper;

import com.example.donezo.dto.PlaceResponseDTO;
import com.example.donezo.dto.PlaceWithRoleDTO;
import com.example.donezo.entity.Membership;
import com.example.donezo.entity.Place;

public class PlaceMapper {

    public static PlaceResponseDTO fromEntityToDTO(Place place){

        return new PlaceResponseDTO(
                place.getId().toString(),
                place.getName(),
                place.getInviteCode());
    }

    public static PlaceWithRoleDTO fromMembershipToPlaceWithRoleDTO(Membership m){

        return new PlaceWithRoleDTO(
                m.getPlace().getId(),
                m.getPlace().getName(),
                m.getRole()
        );
    }

}
