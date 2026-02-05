package com.bookingapp.controller;

import com.bookingapp.dto.ApiResponse;
import com.bookingapp.dto.auth.*;
import com.bookingapp.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * Authentication Controller
 * 
 * Handles user authentication endpoints:
 * - User registration
 * - User login
 * - Token refresh
 * - User profile
 * - Logout
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Validated
@Slf4j
@CrossOrigin(origins = "*")
public class AuthController {
    
    private final AuthService authService;
    
    /**
     * User login endpoint
     * Returns JWT access token and refresh token
     */
    @PostMapping("/login")
    public ResponseEntity<JwtResponse> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        log.info("Login attempt for user: {}", loginRequest.getUsernameOrEmail());
        
        try {
            JwtResponse jwtResponse = authService.authenticateUser(loginRequest);
            log.info("Login successful for user: {}", jwtResponse.getUsername());
            return ResponseEntity.ok(jwtResponse);
        } catch (Exception e) {
            log.error("Login failed for user: {}", loginRequest.getUsernameOrEmail(), e);
            throw e;
        }
    }
    
    /**
     * User registration endpoint
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse> registerUser(@Valid @RequestBody SignupRequest signupRequest) {
        log.info("Registration attempt for user: {}", signupRequest.getUsername());
        
        try {
            ApiResponse response = authService.registerUser(signupRequest);
            
            if (response.isSuccess()) {
                log.info("Registration successful for user: {}", signupRequest.getUsername());
                return ResponseEntity.ok(response);
            } else {
                log.warn("Registration failed for user: {} - {}", signupRequest.getUsername(), response.getMessage());
                return ResponseEntity.badRequest().body(response);
            }
        } catch (Exception e) {
            log.error("Registration error for user: {}", signupRequest.getUsername(), e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Registration failed: " + e.getMessage()));
        }
    }
    
    /**
     * Refresh token endpoint
     * Generate new access token using refresh token
     */
    @PostMapping("/refresh")
    public ResponseEntity<JwtResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        log.info("Token refresh attempt");
        
        try {
            JwtResponse jwtResponse = authService.refreshToken(request);
            log.info("Token refresh successful for user: {}", jwtResponse.getUsername());
            return ResponseEntity.ok(jwtResponse);
        } catch (Exception e) {
            log.error("Token refresh failed", e);
            return ResponseEntity.badRequest().build();
        }
    }
    
    /**
     * Get current user profile
     * Requires authentication
     */
    @GetMapping("/profile")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<UserProfileResponse> getCurrentUser() {
        log.info("Profile request");
        
        try {
            UserProfileResponse profile = authService.getCurrentUserProfile();
            return ResponseEntity.ok(profile);
        } catch (Exception e) {
            log.error("Error fetching user profile", e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * Logout endpoint
     * Invalidates refresh token
     */
    @PostMapping("/logout")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse> logout() {
        log.info("Logout request");
        
        try {
            ApiResponse response = authService.logout();
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Logout error", e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Logout failed"));
        }
    }
    
    /**
     * Test endpoint for authenticated users
     */
    @GetMapping("/test/user")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse> userAccess() {
        return ResponseEntity.ok(ApiResponse.success("User access granted"));
    }
    
    /**
     * Test endpoint for admin users
     */
    @GetMapping("/test/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse> adminAccess() {
        return ResponseEntity.ok(ApiResponse.success("Admin access granted"));
    }
}