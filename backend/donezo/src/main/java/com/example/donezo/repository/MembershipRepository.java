package com.example.donezo.repository;

import com.example.donezo.entity.Membership;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MembershipRepository extends JpaRepository<Membership, UUID> {

    @Query(
            """
                SELECT COUNT(m) > 0 
                FROM Membership m
                WHERE m.user.id = :userId
                AND LOWER(m.place.name) = LOWER(:name)
            """
    )
    boolean isUserMemberOfPlaceWithSameName(@Param("name") String name, @Param("userId") UUID userId);

    boolean existsByUserIdAndPlaceId(UUID userId, UUID placeId);

    Optional<Membership> findByUserIdAndPlaceId(UUID userId, UUID placeId);

    @EntityGraph(attributePaths = {"user", "place"})
    Optional<Membership> findWithUserAndPlaceByUserIdAndPlaceId(UUID userId, UUID placeId);

    @EntityGraph(attributePaths = {"user"})
    Optional<Membership> findWithUserByUserIdAndPlaceId(UUID userId, UUID placeId);

    @EntityGraph(attributePaths = {"place"})
    List<Membership> findAllWithPlaceByUserIdOrderByPlaceNameAscPlaceIdAsc(UUID userId);
}
