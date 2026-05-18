package com.septeo.ulyses.technical.test.repository;

import com.septeo.ulyses.technical.test.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository interface for AppUser entity.
 */
@Repository
public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    /**
     * Find an application user by its username.
     *
     * @param username the username to look up
     * @return an Optional containing the user if found, or empty if not found
     */
    Optional<AppUser> findByUsername(String username);

    /**
     * Check whether an application user with the given username exists.
     *
     * @param username the username to check
     * @return {@code true} if a user with that username exists
     */
    boolean existsByUsername(String username);
}
