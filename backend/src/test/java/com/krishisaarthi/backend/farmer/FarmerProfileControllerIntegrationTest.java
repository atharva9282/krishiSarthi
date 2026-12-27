package com.krishisaarthi.backend.farmer;

import com.krishisaarthi.backend.auth.entity.Role;
import com.krishisaarthi.backend.auth.entity.User;

import com.krishisaarthi.backend.auth.repo.UserRepository;
import com.krishisaarthi.backend.auth.security.TokenService;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FarmerProfileControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TokenService jwtService;

    private User createUser(Role role) {

        User user = new User(
                "test-" + java.util.UUID.randomUUID() + "@example.com",
                "unused-password-hash",
                role
        );

        return userRepository.saveAndFlush(user);
    }

    private String generateToken(User user) {
        return jwtService.generateAccessToken(user).value();
    }

    private String profileRequest(String name) {

        return """
                {
                    "fullName": "%s",
                    "phoneNumber": "+919876543210",
                    "preferredLanguage": "mr",
                    "state": "Maharashtra",
                    "district": "Pune",
                    "village": "Baramati"
                }
                """.formatted(name);
    }

    @Test
    void shouldCreateFarmerProfile() throws Exception {

        User farmer = createUser(Role.FARMER);
        String token = generateToken(farmer);

        mockMvc.perform(post("/api/v1/farmers/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileRequest("Rahul Patil")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.fullName").value("Rahul Patil"));
    }

    @Test
    void shouldRetrieveOwnProfile() throws Exception {

        User farmer = createUser(Role.FARMER);
        String token = generateToken(farmer);

        mockMvc.perform(post("/api/v1/farmers/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileRequest("Rahul Patil")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/farmers/me/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Rahul Patil"));
    }

    @Test
    void shouldUpdateOwnProfile() throws Exception {

        User farmer = createUser(Role.FARMER);
        String token = generateToken(farmer);

        mockMvc.perform(post("/api/v1/farmers/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileRequest("Rahul Patil")))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/v1/farmers/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileRequest("Rahul Deshmukh")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Rahul Deshmukh"));
    }

    @Test
    void shouldRejectDuplicateProfileCreation() throws Exception {

        User farmer = createUser(Role.FARMER);
        String token = generateToken(farmer);

        String request = profileRequest("Rahul Patil");

        mockMvc.perform(post("/api/v1/farmers/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/farmers/me/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldNotAllowOneFarmerToAccessAnotherFarmersProfile()
            throws Exception {

        User farmerA = createUser(Role.FARMER);
        User farmerB = createUser(Role.FARMER);

        String tokenA = generateToken(farmerA);
        String tokenB = generateToken(farmerB);

        mockMvc.perform(post("/api/v1/farmers/me/profile")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileRequest("Farmer A")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/farmers/me/profile")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectUnauthenticatedRequest() throws Exception {

        mockMvc.perform(get("/api/v1/farmers/me/profile"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectAdminFromFarmerOnlyEndpoint() throws Exception {

        User admin = createUser(Role.ADMIN);
        String token = generateToken(admin);

        mockMvc.perform(get("/api/v1/farmers/me/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}