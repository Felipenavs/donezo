package com.example.donezo.repository;

import com.example.donezo.entity.DonezoUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface DonezoUserRepository extends JpaRepository<DonezoUser, UUID> {

    @Query("SELECT u FROM DonezoUser u WHERE lower(u.email) = lower(:email)")
    Optional<DonezoUser> findByEmail(@Param("email") String email);

    @Query("SELECT u FROM DonezoUser u WHERE lower(u.username) = lower(:username)")
    Optional<DonezoUser> findByUserName(@Param("username") String username);

    @Query("SELECT COUNT(u) > 0 FROM DonezoUser u WHERE lower(u.email) = lower(:email)")
    boolean existsByEmail(@Param("email") String email);

    @Query("SELECT COUNT(u) > 0 FROM DonezoUser u WHERE lower(u.username) = lower(:username)")
    boolean existsByUserName(@Param("username") String username);

}
