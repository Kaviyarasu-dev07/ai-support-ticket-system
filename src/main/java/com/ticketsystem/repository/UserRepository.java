package com.ticketsystem.repository;

import com.ticketsystem.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Provides built-in CRUD database operations for the User entity.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {
}
