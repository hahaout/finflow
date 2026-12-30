package com.finflow.security;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.finflow.customer.Customer;
import com.finflow.customer.CustomerRepository;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final CustomerRepository customerRepository;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(
            AuthenticationManager authenticationManager,
            CustomerRepository customerRepository,
            JwtService jwtService,
            RefreshTokenService refreshTokenService) {

        this.authenticationManager = authenticationManager;
        this.customerRepository = customerRepository;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    public LoginResponse login(LoginRequest request) {

        Authentication authentication =
                authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                        request.email(),
                        request.password()
                    )
                );

        Customer customer = customerRepository
                .findByEmail(authentication.getName())
                .orElseThrow();

        String token = jwtService.generateToken(
                customer.getEmail(),
                customer.getId(),
                customer.getRole()
        );

        return new LoginResponse(
                token,
                "Bearer",
                jwtService.getExpirationSeconds()
        );
    }
    
    public RefreshResponse refresh(RefreshRequest request) {

        RotatedRefreshToken rotated =
                refreshTokenService.rotateRefreshToken(
                        request.refreshToken()
                );

        Customer customer = rotated.customer();

        String newAccessToken = jwtService.generateToken(
                customer.getEmail(),
                customer.getId(),
                customer.getRole()
        );

        return new RefreshResponse(
                newAccessToken,
                rotated.refreshToken(),
                "Bearer",
                jwtService.getExpirationSeconds()
        );
    }
}