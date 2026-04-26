package com.uniprint.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;

/**
 * User entity representing a user in the system
 * Maps to MongoDB 'users' collection
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "users")
public class User {

    @Id
    private String id;

    @Field("username")
    private String username;

    @Field("password")
    private String password;

    @Field("email")
    @Indexed(unique = true)
    private String email;

    @Field("avatar")
    @Builder.Default
    private String avatar = "https://i.ibb.co/VgF6dgQ/9440461.jpg";

    @Field("displayName")
    private String displayName;

    @Field("googleId")
    @Indexed
    private String googleId;

    @Field("verified")
    @Builder.Default
    private Boolean verified = false;

    @Field("lastLogin")
    @Builder.Default
    private LocalDateTime lastLogin = LocalDateTime.now();

    @Field("plan")
    @Builder.Default
    private PlanType plan = PlanType.FREE;

    @Field("createdAt")
    private LocalDateTime createdAt;

    @Field("updatedAt")
    private LocalDateTime updatedAt;

    /**
     * Enum for user plan types
     */
    public enum PlanType {
        FREE,
        PREMIUM,
        ENTERPRISE
    }
}
