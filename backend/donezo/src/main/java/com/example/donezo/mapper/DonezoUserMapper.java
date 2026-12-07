package com.example.donezo.mapper;

import com.example.donezo.dto.RegisterRequestDTO;
import com.example.donezo.dto.UserTaskDTO;
import com.example.donezo.entity.DonezoUser;

public class DonezoUserMapper {

    public static DonezoUser fromRegisterRequestToEntity(RegisterRequestDTO request){
        DonezoUser user = new DonezoUser();
        user.setEmail(request.email());
        user.setUsername(request.username());
        return user;
    }

    public static UserTaskDTO fromEntityToTaskDTO(DonezoUser user){

        return new UserTaskDTO(
                user.getId().toString(),
                user.getUsername()
        );
    }
}
