package com.example.donezo.repository;

import com.example.donezo.entity.DonezoMembership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface DonezoMembershipRepository extends JpaRepository<DonezoMembership, UUID> {

    @Query(
            """
                SELECT COUNT(m) > 0 
                FROM DonezoMembership m
                WHERE m.user.id = :userId
                AND LOWER(m.place.name) = LOWER(:name)
            """
    )
    boolean isUserMemberOfPlaceWithSameName(@Param("name") String name, @Param("userId") UUID userId);

}
