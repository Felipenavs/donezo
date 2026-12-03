package com.example.donezo.repository;

import com.example.donezo.entity.Place;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PlaceRepository extends JpaRepository<Place, UUID> {
    boolean existsByInviteCode(String inviteCode);
}
