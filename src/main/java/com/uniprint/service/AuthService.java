package com.uniprint.service;

import com.uniprint.dto.RegisterRequest;
import com.uniprint.dto.UserResponse;
import com.uniprint.entity.User;
import com.uniprint.exception.ApiException;
import com.uniprint.repository.UserRepository;
import com.uniprint.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Authentication service handling user registration, login, and related operations
 * Maps to TypeScript auth.controller.ts
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    /**
     * Register a new user
     * @param request Registration request containing email, username, and password
     * @return UserResponse with user details and JWT token
     */
    public UserResponse register(RegisterRequest request) {
        // Check if user already exists
        Optional<User> existingUser = userRepository.findByEmailAndVerified(request.getEmail(), true);
        if (existingUser.isPresent()) {
            throw ApiException.conflict("User with email already exists");
        }

        // Hash password
        String hashedPassword = passwordEncoder.encode(request.getPassword());

        // Create or update user
        User user = userRepository.findByEmail(request.getEmail())
                .map(existing -> {
                    existing.setPassword(hashedPassword);
                    existing.setUsername(request.getUsername());
                    existing.setUpdatedAt(LocalDateTime.now());
                    return existing;
                })
                .orElse(User.builder()
                        .email(request.getEmail())
                        .username(request.getUsername())
                        .password(hashedPassword)
                        .verified(false)
                        .plan(User.PlanType.FREE)
                        .createdAt(LocalDateTime.now())
                        .updatedAt(LocalDateTime.now())
                        .build());

        user = userRepository.save(user);

        // Generate JWT token
        String token = jwtTokenProvider.generateToken(user.getId());

        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .avatar(user.getAvatar())
                .displayName(user.getDisplayName())
                .verified(user.getVerified())
                .plan(user.getPlan().name().toLowerCase())
                .token(token)
                .build();
    }

    /**
     * Login a user
     * @param email User's email
     * @param password User's password
     * @return JWT token
     */
    public String login(String email, String password) {
        // Find user by email
        Optional<User> userOptional = userRepository.findByEmail(email);
        if (userOptional.isEmpty()) {
            throw ApiException.badRequest("User is not registered");
        }

        User user = userOptional.get();

        // Check password
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw ApiException.unauthorized("Password is incorrect");
        }

        // Update last login
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        // Generate and return token
        return jwtTokenProvider.generateToken(user.getId());
    }

    /**
     * Get user by ID
     * @param userId User ID
     * @return User entity
     */
    public User getUserById(String userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found"));
    }

    /**
     * Get user by Google ID
     * @param googleId Google OAuth ID
     * @return Optional containing user if found
     */
    public Optional<User> getUserByGoogleId(String googleId) {
        return userRepository.findByGoogleId(googleId);
    }

    /**
     * Get user by email
     * @param email User's email
     * @return Optional containing user if found
     */
    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    /**
     * Create or update user from Google OAuth
     * @param googleId Google OAuth ID
     * @param email User's email
     * @param displayName User's display name
     * @return User entity
     */
    public User createOrUpdateGoogleUser(String googleId, String email, String displayName) {
        Optional<User> existingUser = userRepository.findByEmail(email);

        User user;
        if (existingUser.isPresent()) {
            user = existingUser.get();
            user.setGoogleId(googleId);
            if (!user.getVerified()) {
                user.setVerified(true);
                user.setUsername(displayName);
                user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
            }
            user.setLastLogin(LocalDateTime.now());
        } else {
            user = User.builder()
                    .googleId(googleId)
                    .username(displayName)
                    .email(email)
                    .verified(true)
                    .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                    .plan(User.PlanType.FREE)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();
        }

        return userRepository.save(user);
    }

    /**
     * Save user entity
     * @param user User entity to save
     * @return Saved user
     */
    public User saveUser(User user) {
        return userRepository.save(user);
    }
}
