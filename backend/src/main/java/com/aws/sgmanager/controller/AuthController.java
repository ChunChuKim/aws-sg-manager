package com.aws.sgmanager.controller;

import com.aws.sgmanager.dto.UserDTO;
import com.aws.sgmanager.model.RefreshToken;
import com.aws.sgmanager.model.User;
import com.aws.sgmanager.repository.UserRepository;
import com.aws.sgmanager.security.JwtUtils;
import com.aws.sgmanager.service.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 인증 컨트롤러
 * - JWT Access Token (2시간)
 * - Refresh Token (7일)
 * - Token Rotation 정책
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder encoder;
    private final JwtUtils jwtUtils;
    private final RefreshTokenService refreshTokenService;
    
    @PostMapping("/signin")
    public ResponseEntity<?> authenticateUser(
            @Valid @RequestBody LoginRequest loginRequest,
            HttpServletRequest request) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    loginRequest.getUsername(),
                    loginRequest.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);

        User userDetails = (User) authentication.getPrincipal();
        String accessToken = jwtUtils.generateJwtToken(authentication);

        // Refresh Token 생성
        String userAgent = request.getHeader("User-Agent");
        String ipAddress = getClientIpAddress(request);

        // 기존 토큰 제한 (최대 5개)
        refreshTokenService.enforceTokenLimit(userDetails.getId(), 5);

        RefreshToken refreshToken = refreshTokenService.createRefreshToken(
            userDetails.getId(),
            userAgent,
            ipAddress);

        List<String> roles = userDetails.getAuthorities().stream()
                .map(item -> item.getAuthority())
                .collect(Collectors.toList());

        // 마지막 로그인 시간 업데이트
        userDetails.setLastLoginAt(LocalDateTime.now());
        userRepository.save(userDetails);

        log.info("User authenticated successfully - username: {}, ip: {}",
            userDetails.getUsername(), ipAddress);

        return ResponseEntity.ok(new JwtResponse(
            accessToken,
            refreshToken.getToken(),
            userDetails.getId(),
            userDetails.getUsername(),
            userDetails.getEmail(),
            userDetails.getFullName(),
            roles));
    }

    /**
     * Refresh Token으로 새로운 Access Token 발급
     * - Token Rotation: 기존 Refresh Token은 폐기하고 새로운 Refresh Token 발급
     */
    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest httpRequest) {

        String requestRefreshToken = request.getRefreshToken();

        return refreshTokenService.findByToken(requestRefreshToken)
            .map(refreshToken -> {
                // 토큰 검증 및 사용 처리
                refreshTokenService.verifyAndMarkAsUsed(refreshToken);

                // 사용자 조회
                User user = userRepository.findById(refreshToken.getUserId())
                    .orElseThrow(() -> new IllegalStateException("User not found"));

                // 새로운 Access Token 생성
                String newAccessToken = jwtUtils.generateTokenFromUsername(user.getUsername());

                // 새로운 Refresh Token 생성 (Token Rotation)
                String userAgent = httpRequest.getHeader("User-Agent");
                String ipAddress = getClientIpAddress(httpRequest);

                RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(
                    user.getId(),
                    userAgent,
                    ipAddress);

                log.info("Token refreshed successfully - username: {}, ip: {}",
                    user.getUsername(), ipAddress);

                return ResponseEntity.ok(new RefreshTokenResponse(
                    newAccessToken,
                    newRefreshToken.getToken(),
                    "Token refreshed successfully"));
            })
            .orElseThrow(() -> new IllegalStateException("Refresh token not found"));
    }

    /**
     * 로그아웃 - 모든 Refresh Token 폐기
     */
    @PostMapping("/logout")
    public ResponseEntity<?> logoutUser(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()) {
            User user = (User) authentication.getPrincipal();
            refreshTokenService.deleteAllUserTokens(user.getId());
            log.info("User logged out - username: {}", user.getUsername());
            return ResponseEntity.ok(new MessageResponse("Logged out successfully"));
        }
        return ResponseEntity.ok(new MessageResponse("Already logged out"));
    }

    /**
     * 클라이언트 IP 주소 추출
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        return request.getRemoteAddr();
    }
    
    @PostMapping("/signup")
    public ResponseEntity<?> registerUser(@Valid @RequestBody SignupRequest signUpRequest) {
        
        if (userRepository.existsByUsername(signUpRequest.getUsername())) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("Error: Username is already taken!"));
        }
        
        if (userRepository.existsByEmail(signUpRequest.getEmail())) {
            return ResponseEntity.badRequest()
                    .body(new MessageResponse("Error: Email is already in use!"));
        }
        
        // Create new user's account
        Set<User.Role> roles = new HashSet<>();
        
        if (signUpRequest.getRole() == null || signUpRequest.getRole().isEmpty()) {
            roles.add(User.Role.ROLE_USER);
        } else {
            signUpRequest.getRole().forEach(role -> {
                switch (role) {
                    case "admin":
                        roles.add(User.Role.ROLE_ADMIN);
                        break;
                    default:
                        roles.add(User.Role.ROLE_USER);
                }
            });
        }
        
        User user = User.builder()
                .username(signUpRequest.getUsername())
                .email(signUpRequest.getEmail())
                .fullName(signUpRequest.getFullName())
                .password(encoder.encode(signUpRequest.getPassword()))
                .roles(roles)
                .enabled(true)
                .accountNonExpired(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
        
        userRepository.save(user);
        
        return ResponseEntity.ok(new MessageResponse("User registered successfully!"));
    }
    
    @GetMapping("/me")
    public ResponseEntity<UserDTO> getCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.unauthorized().build();
        }
        
        User user = (User) authentication.getPrincipal();
        
        UserDTO userDTO = UserDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .roles(user.getRoles())
                .enabled(user.isEnabled())
                .createdAt(user.getCreatedAt())
                .lastLoginAt(user.getLastLoginAt())
                .build();
        
        return ResponseEntity.ok(userDTO);
    }
    
    // Request/Response DTOs
    @lombok.Data
    public static class LoginRequest {
        @jakarta.validation.constraints.NotBlank
        private String username;
        
        @jakarta.validation.constraints.NotBlank
        private String password;
    }
    
    @lombok.Data
    public static class SignupRequest {
        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(min = 3, max = 20)
        private String username;
        
        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(max = 50)
        @jakarta.validation.constraints.Email
        private String email;
        
        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(max = 100)
        private String fullName;
        
        private Set<String> role;
        
        @jakarta.validation.constraints.NotBlank
        @jakarta.validation.constraints.Size(min = 6, max = 40)
        private String password;
    }
    
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class JwtResponse {
        private String token;
        private String refreshToken;
        private String type = "Bearer";
        private String id;
        private String username;
        private String email;
        private String fullName;
        private List<String> roles;

        public JwtResponse(String accessToken, String refreshToken, String id, String username,
                          String email, String fullName, List<String> roles) {
            this.token = accessToken;
            this.refreshToken = refreshToken;
            this.id = id;
            this.username = username;
            this.email = email;
            this.fullName = fullName;
            this.roles = roles;
        }
    }

    @lombok.Data
    public static class RefreshTokenRequest {
        @jakarta.validation.constraints.NotBlank
        private String refreshToken;
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    public static class RefreshTokenResponse {
        private String accessToken;
        private String refreshToken;
        private String message;
        private String type = "Bearer";

        public RefreshTokenResponse(String accessToken, String refreshToken, String message) {
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.message = message;
        }
    }

    @lombok.Data
    @lombok.AllArgsConstructor
    public static class MessageResponse {
        private String message;
    }
}
