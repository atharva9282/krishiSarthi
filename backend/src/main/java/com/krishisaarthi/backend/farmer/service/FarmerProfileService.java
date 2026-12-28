package com.krishisaarthi.backend.farmer.service;

import com.krishisaarthi.backend.auth.entity.User;
import com.krishisaarthi.backend.auth.repo.UserRepository;
import com.krishisaarthi.backend.common.exception.ResourceAlreadyExistsException;
import com.krishisaarthi.backend.common.exception.ResourceNotFoundException;
import com.krishisaarthi.backend.farmer.dto.FarmerProfileRequest;
import com.krishisaarthi.backend.farmer.dto.FarmerProfileResponse;
import com.krishisaarthi.backend.farmer.entity.FarmerProfile;
import com.krishisaarthi.backend.farmer.repository.FarmerProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class FarmerProfileService {

    private final FarmerProfileRepository profileRepository;
    private final UserRepository userRepository;

    public FarmerProfileService(FarmerProfileRepository profileRepository, UserRepository userRepository) {
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public FarmerProfileResponse createProfile(UUID userId, FarmerProfileRequest request)
    {
        if (profileRepository.existsByUser_Id(userId)) {
            throw new ResourceAlreadyExistsException(
                    "Farmer profile already exists"
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User account not found"
                        )
                );

        FarmerProfile profile = new FarmerProfile(
                user,
                request.fullName(),
                request.phoneNumber(),
                request.preferredLanguage(),
                request.state(),
                request.district(),
                request.village()
        );

        FarmerProfile savedProfile = profileRepository.save(profile);
        return mapToResponse(savedProfile);
    }

    @Transactional(readOnly = true)
    public FarmerProfileResponse getProfile(UUID userId) {

        FarmerProfile profile = profileRepository.findByUser_Id(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Farmer profile not found"
                        )
                );

        return mapToResponse(profile);
    }

    @Transactional
    public FarmerProfileResponse updateProfile(
            UUID userId,
            FarmerProfileRequest request
    ) {

        FarmerProfile profile = profileRepository.findByUser_Id(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Farmer profile not found"
                        )
                );

        profile.updateProfile(
                request.fullName(),
                request.phoneNumber(),
                request.preferredLanguage(),
                request.state(),
                request.district(),
                request.village()
        );

        return mapToResponse(profileRepository.save(profile));
    }


    private FarmerProfileResponse mapToResponse(
            FarmerProfile profile
    ) {

        return new FarmerProfileResponse(
                profile.getId(),
                profile.getUser().getId(),
                profile.getFullName(),
                profile.getPhoneNumber(),
                profile.getPreferredLanguage(),
                profile.getState(),
                profile.getDistrict(),
                profile.getVillage(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
