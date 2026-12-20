package com.ticketsystem.repository;

import com.ticketsystem.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Provides built-in CRUD and custom lookup operations for the User entity.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Spring Data JPA automatically generates SQL: SELECT * FROM users WHERE email = ?
    Optional<User> findByEmail(String email);

    // Checks quickly whether an account with this email already exists
    boolean existsByEmail(String email);
}
