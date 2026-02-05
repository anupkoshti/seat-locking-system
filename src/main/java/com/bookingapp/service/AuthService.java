package com.bookingapp.service;

import com.bookingapp.dto.ApiResponse;
import com.bookingapp.dto.auth.*;
import com.bookingapp.entity.RefreshToken;
import com.bookingapp.entity.Role;
import com.bookingapp.entity.User;
import com.bookingapp.repository.RefreshTokenRepository;
import com.bookingapp.repository.RoleRepository;
import com.bookingapp.repository.UserRepository;
import com.bookingapp.security.JwtUtils;
import com.bookingapp.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Authentication Service
 * 
 * Handles user registration, login, token refresh, and user management
 * Integrates with JWT for stateless authentication
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
    
    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    
    /**
     * Authenticate user and return JWT tokens
     */
    @Transactional
    public JwtResponse authenticateUser(LoginRequest loginRequest) {
        log.info("Authenticating user: {}", loginRequest.getUsernameOrEmail());
        
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getUsernameOrEmail(),
                        loginRequest.getPassword()
                )
        );
        
        SecurityContextHolder.getContext().setAuthentication(authentication);
        
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        String accessToken = jwtUtils.generateJwtToken(authentication);
        String refreshToken = createRefreshToken(userPrincipal.getId());
        
        List<String> roles = userPrincipal.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .collect(Collectors.toList());
        
        log.info("User authenticated successfully: {}", userPrincipal.getUsername());
        
        return new JwtResponse(
                accessToken,
                refreshToken,
                userPrincipal.getId(),
                userPrincipal.getUsername(),
                userPrincipal.getEmail(),
                userPrincipal.getFirstName(),
                userPrincipal.getLastName(),
                roles
        );
    }
    
    /**
     * Register new user
     */
    @Transactional
    public ApiResponse registerUser(SignupRequest signupRequest) {
        log.info("Registering new user: {}", signupRequest.getUsername());
        
        // Check if username exists
        if (userRepository.existsByUsername(signupRequest.getUsername())) {
            return ApiResponse.error("Username is already taken!");
        }
        
        // Check if email exists
        if (userRepository.existsByEmail(signupRequest.getEmail())) {
            return ApiResponse.error("Email is already in use!");
        }
        
        // Create new user
        User user = User.builder()
                .username(signupRequest.getUsername())
                .email(signupRequest.getEmail())
                .password(passwordEncoder.encode(signupRequest.getPassword()))
                .firstName(signupRequest.getFirstName())
                .lastName(signupRequest.getLastName())
                .phone(signupRequest.getPhone())
                .isActive(true)
                .build();
        
        // Assign default role
        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new RuntimeException("Default role not found"));
        
        Set<Role> roles = new HashSet<>();
        roles.add(userRole);
        user.setRoles(roles);
        
        userRepository.save(user);
        
        log.info("User registered successfully: {}", user.getUsername());
        
        return ApiResponse.success("User registered successfully");
    }
    
    /**
     * Refresh access token using refresh token
     */
    @Transactional
    public JwtResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();
        
        return refreshTokenRepository.findByToken(refreshToken)
                .map(this::verifyRefreshToken)
                .map(RefreshToken::getUser)
                .map(user -> {
                    String newAccessToken = jwtUtils.generateJwtToken(user.getUsername());
                    String newRefreshToken = createRefreshToken(user.getId());
                    
                    List<String> roles = user.getRoles().stream()
                            .map(Role::getName)
                            .collect(Collectors.toList());
                    
                    return new JwtResponse(
                            newAccessToken,
                            newRefreshToken,
                            user.getId(),
                            user.getUsername(),
                            user.getEmail(),
                            user.getFirstName(),
                            user.getLastName(),
                            roles
                    );
                })
                .orElseThrow(() -> new RuntimeException("Refresh token is not valid"));
    }
    
    /**
     * Get current user profile
     */
    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUserProfile() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        List<String> roles = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toList());
        
        return UserProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .phone(user.getPhone())
                .roles(roles)
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
    
    /**
     * Logout user by invalidating refresh token
     */
    @Transactional
    public ApiResponse logout() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        refreshTokenRepository.deleteByUser(user);
        
        log.info("User logged out: {}", user.getUsername());
        
        return ApiResponse.success("User logged out successfully");
    }
    
    /**
     * Create refresh token for user
     */
    private String createRefreshToken(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        // Delete existing refresh token
        refreshTokenRepository.deleteByUser(user);
        
        // Create new refresh token
        String tokenValue = jwtUtils.generateRefreshToken();
        
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(tokenValue)
                .expiryDate(LocalDateTime.now().plusDays(7)) // 7 days
                .build();
        
        refreshTokenRepository.save(refreshToken);
        
        return tokenValue;
    }
    
    /**
     * Verify refresh token validity
     */
    private RefreshToken verifyRefreshToken(RefreshToken token) {
        if (token.isExpired()) {
            refreshTokenRepository.delete(token);
            throw new RuntimeException("Refresh token is expired. Please login again.");
        }
        
        return token;
    }
    
    /**
     * Clean up expired refresh tokens (scheduled task)
     */
    @Transactional
    public void cleanupExpiredTokens() {
        refreshTokenRepository.deleteExpiredTokens(LocalDateTime.now());
    }
}