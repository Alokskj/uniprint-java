package com.uniprint.repository;

import com.uniprint.entity.User;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository interface for User entity operations
 */
@Repository
public interface UserRepository extends MongoRepository<User, String> {

    /**
     * Find user by email
     * @param email User's email address
     * @return Optional containing user if found
     */
    Optional<User> findByEmail(String email);

    /**
     * Find user by email and verified status
     * @param email User's email address
     * @param verified Verification status
     * @return Optional containing user if found
     */
    Optional<User> findByEmailAndVerified(String email, Boolean verified);

    /**
     * Find user by Google ID
     * @param googleId Google OAuth ID
     * @return Optional containing user if found
     */
    Optional<User> findByGoogleId(String googleId);

    /**
     * Check if user exists by email
     * @param email User's email address
     * @return true if user exists
     */
    boolean existsByEmail(String email);
}
