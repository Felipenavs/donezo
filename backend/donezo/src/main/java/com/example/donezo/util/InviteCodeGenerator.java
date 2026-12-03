package com.example.donezo.util;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class InviteCodeGenerator {

    private static final SecureRandom random = new SecureRandom();
    public static final int CODE_LENGTH = 8;
    public static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";


    public String generateCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int k = 0; k < CODE_LENGTH; k++) {
            int c = random.nextInt(ALPHABET.length());
            code.append(ALPHABET.charAt(c));
        }
        return code.toString();
    }


}
