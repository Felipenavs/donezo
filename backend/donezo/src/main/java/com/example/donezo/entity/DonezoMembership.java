package com.example.donezo.entity;

import com.example.donezo.entity.enums.Role;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
@Table(name = "membership")
public class DonezoMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @NotNull
    @NotEmpty
    @Enumerated(EnumType.STRING)
    private Role role;

    @NotNull
    private DonezoUser user;

    @NotNull
    private Place place;

}
