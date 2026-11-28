package com.example.donezo.service.impl;

import com.example.donezo.dto.LoginRequestDTO;
import com.example.donezo.dto.RegisterRequestDTO;
import com.example.donezo.dto.AuthResponseDTO;
import com.example.donezo.exception.enums.DonezoError;
import com.example.donezo.exception.DonezoException;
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
            throw new DonezoException(DonezoError.AUTH_USERNAME_ALREADY_TAKEN);
        }

        if(userRepository.existsByEmail(request.email())){
            throw new DonezoException(DonezoError.AUTH_EMAIL_ALREADY_TAKEN);
        }

        var passwordHashed = passwordEncoder.encode(request.password());
        var user = DonezoUserMapper.fromRegisterRequestToEntity(request);
        user.setPasswordHash(passwordHashed);

        try{
            user = userRepository.saveAndFlush(user);
        }catch (DataIntegrityViolationException e){
            throw new DonezoException(DonezoError.AUTH_EMAIL_OR_USERNAME_ALREADY_TAKEN, e);
        }

        Jwt jwt = jwtService.generateJwt(user.getId().toString());

        return toAuthResponseDTO(jwt);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponseDTO login(LoginRequestDTO request) {

        var user = userRepository
                .findByUserName(request.username())
                .orElseThrow(() -> new DonezoException(DonezoError.AUTH_INVALID_LOGIN_CREDENTIALS));

        if(!passwordEncoder.matches(request.password(), user.getPasswordHash())){
            throw new DonezoException(DonezoError.AUTH_INVALID_LOGIN_CREDENTIALS);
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
