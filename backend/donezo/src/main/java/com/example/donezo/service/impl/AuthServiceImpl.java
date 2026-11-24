package com.example.donezo.service.impl;

import com.example.donezo.dto.LoginRequestDTO;
import com.example.donezo.dto.RegisterRequestDTO;
import com.example.donezo.dto.AuthResponseDTO;
import com.example.donezo.mapper.DonezoUserMapper;
import com.example.donezo.repository.DonezoUserRepository;
import com.example.donezo.service.AuthService;
import com.example.donezo.service.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

@Service
@Transactional
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final DonezoUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Override
    public AuthResponseDTO register(RegisterRequestDTO request) {

        if(userRepository.existsByUserName(request.username())){
            //TODO: CHANGE TO CUSTOM EXCEPTION
            throw new RuntimeException("Username already exists");
        }

        if(userRepository.existsByEmail(request.email())){
            //TODO: CHANGE TO CUSTOM EXCEPTION
            throw new RuntimeException("Email already exists");
        }

        var passwordHashed = passwordEncoder.encode(request.password());
        var user = DonezoUserMapper.fromRegisterRequestToEntity(request);
        user.setPasswordHash(passwordHashed);

        try{
            user = userRepository.saveAndFlush(user);
        }catch (DataIntegrityViolationException e){
            //TODO: CHANGE TO CUSTOM EXCEPTION
            throw new RuntimeException("Email or username already exists", e);
        }

        Jwt jwt = jwtService.generateJwt(user.getId().toString());

        return toAuthResponseDTO(jwt);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponseDTO login(LoginRequestDTO request) {

        var user = userRepository
                .findByUserName(request.username())
                .orElseThrow(() -> new RuntimeException("Invalid username or password")); //TODO: CHANGE TO CUSTOM EXCEPTION

        if(!passwordEncoder.matches(request.password(), user.getPasswordHash())){
            throw new RuntimeException("Invalid username or password"); //TODO: CHANGE TO CUSTOM EXCEPTION
        }

        Jwt jwt = jwtService.generateJwt(user.getId().toString());

        return toAuthResponseDTO(jwt);
    }

    private AuthResponseDTO toAuthResponseDTO(Jwt jwt) {
        return new AuthResponseDTO(
                jwt.getTokenValue(),
                "Bearer",
                Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()).toSeconds());
    }
}
