package com.krishisaarthi.backend.farmer.entity;

import com.krishisaarthi.backend.auth.entity.User;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "farmer_profiles")
@Getter
public class FarmerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "phone_number", length = 16)
    private String phoneNumber;

    @Column(name = "preferred_language", nullable = false, length = 10)
    private String preferredLanguage;

    @Column(nullable = false, length = 100)
    private String state;

    @Column(nullable = false, length = 100)
    private String district;

    @Column(nullable = false, length = 120)
    private String village;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected FarmerProfile() {
        // Required by JPA
    }

    public FarmerProfile(
            User user,
            String fullName,
            String phoneNumber,
            String preferredLanguage,
            String state,
            String district,
            String village
    ) {
        this.user = user;
        updateProfile(
                fullName,
                phoneNumber,
                preferredLanguage,
                state,
                district,
                village
        );
    }



    public void updateProfile(
            String fullName,
            String phoneNumber,
            String preferredLanguage,
            String state,
            String district,
            String village
    ) {
        this.fullName = fullName.trim();

        this.phoneNumber = (phoneNumber == null || phoneNumber.isBlank()) ? null : phoneNumber.trim();

        this.preferredLanguage = preferredLanguage.trim().toLowerCase(Locale.ROOT);

        this.state = state.trim();
        this.district = district.trim();
        this.village = village.trim();
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }


}
