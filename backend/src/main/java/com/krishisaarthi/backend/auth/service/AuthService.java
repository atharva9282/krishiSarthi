package com.krishisaarthi.backend.auth.service;

import com.krishisaarthi.backend.auth.dto.AuthResponse;
import com.krishisaarthi.backend.auth.dto.LoginRequest;
import com.krishisaarthi.backend.auth.dto.RegisterRequest;
import com.krishisaarthi.backend.auth.entity.Role;
import com.krishisaarthi.backend.auth.entity.User;
import com.krishisaarthi.backend.auth.exception.EmailAlreadyRegisteredException;
import com.krishisaarthi.backend.auth.repo.UserRepository;
import com.krishisaarthi.backend.auth.security.TokenService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public AuthService(UserRepository userRepository, PasswordEncoder encoder, AuthenticationManager authenticationManager, TokenService tokenService) {
        this.userRepository = userRepository;
        this.encoder = encoder;
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request)
    {
        String email = normalizeEmail(request.email());

        if(userRepository.existsByEmail(email)){
            throw new EmailAlreadyRegisteredException("An account with this email already exists");
        }

        String encodedPassword = encoder.encode(request.password());

        User user = new User(email, encodedPassword, Role.FARMER);

        User savedUser = userRepository.save(user);
        return createAuthResponse(savedUser);
    }

    public AuthResponse login(LoginRequest request)
    {
        String email = normalizeEmail(request.email());
        authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        email,
                        request.password()
                )
        );

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password"));

        return createAuthResponse(user);


    }

    private AuthResponse createAuthResponse(User user)
    {
        TokenService.IssuedToken issuedToken = tokenService.generateAccessToken(user);

        return new AuthResponse(
                user.getId(),
                user.getEmail(),
                user.getRole(),
                issuedToken.value(),
                "Bearer",
                issuedToken.expiresAt()
        );
    }


    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
