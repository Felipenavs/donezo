package com.example.donezo.service;

import org.springframework.security.oauth2.jwt.Jwt;

public interface JwtService {
    Jwt generateJwt(String subjectId);
}
