package com.example.donezo.entity;

import com.example.donezo.entity.enums.DonezoMembershipRole;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Getter
@Setter
@Table(name = "membership")
public class DonezoMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Setter(AccessLevel.NONE)
    private UUID id;

    @NotNull
    @Enumerated(EnumType.STRING)
    private DonezoMembershipRole role;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private DonezoUser user;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "place_id")
    private Place place;

    public static DonezoMembership createMembership(Place place, DonezoUser user, DonezoMembershipRole role) {
        DonezoMembership membership = new DonezoMembership();
        membership.place = place;
        membership.user = user;
        membership.role = role;
        return membership;
    }

}
