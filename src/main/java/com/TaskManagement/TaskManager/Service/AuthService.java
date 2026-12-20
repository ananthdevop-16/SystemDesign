package com.TaskManagement.TaskManager.Service;

import com.TaskManagement.TaskManager.DTO.LoginRequest;
import com.TaskManagement.TaskManager.DTO.LoginResponse;
import com.TaskManagement.TaskManager.Model.User;
import com.TaskManagement.TaskManager.Repository.UserRepository;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            JwtService jwtService
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {

        //If the credentials are correct, it returns an authenticated Authentication object.
        //
        //If the credentials are incorrect, it throws an AuthenticationException. JWT generation will not execute.
        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                request.getUsername().trim(),
                                request.getPassword()
                        )
                );

        User user = userRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid credentials")
                );

        String token = jwtService.generateToken(user);

        return new LoginResponse(
                token,
                "Bearer",
                jwtService.getExpiration()
        );
    }
}