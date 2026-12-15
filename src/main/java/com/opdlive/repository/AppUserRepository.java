package com.opdlive.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.opdlive.entity.AppUser;
import com.opdlive.enums.Role;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByRole(Role role);
}
