package com.krishisaarthi.backend.farmer.repository;

import com.krishisaarthi.backend.farmer.entity.FarmerProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface FarmerProfileRepository extends JpaRepository<FarmerProfile, UUID> {

    Optional<FarmerProfile> findByUser_Id(UUID userId);

    boolean existsByUser_Id(UUID userId);
}
