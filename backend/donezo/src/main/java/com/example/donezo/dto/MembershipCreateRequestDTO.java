package com.example.donezo.dto;

import com.example.donezo.util.InviteCodeGenerator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.Locale;

public record MembershipCreateRequestDTO(
        @NotBlank
        @Pattern(regexp = "[" + InviteCodeGenerator.ALPHABET + "]{8}")
        String inviteCode
) {
    public MembershipCreateRequestDTO {
        inviteCode = inviteCode == null ? null : inviteCode.trim().toUpperCase(Locale.ROOT);
    }
}
