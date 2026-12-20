package com.ticketsystem.repository;

import com.ticketsystem.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Provides built-in CRUD database operations for the Comment entity.
 */
@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
}
