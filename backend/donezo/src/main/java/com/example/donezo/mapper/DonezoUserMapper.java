package com.example.donezo.mapper;

import com.example.donezo.dto.RegisterRequestDTO;
import com.example.donezo.entity.DonezoUser;

import java.util.Locale;

public class DonezoUserMapper {

    public static DonezoUser fromRegisterRequestToEntity(RegisterRequestDTO request){
        DonezoUser user = new DonezoUser();
        user.setEmail(request.email());
        user.setUsername(request.username());
        return user;
    }



}
