package com.autoqa.studio.identity;

import com.autoqa.studio.common.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record UserProfile(
            String userId,
            String tenantId,
            String tenantName,
            String email,
            String fullName,
            String role
    ) {}

    public record LoginResponse(
            String accessToken,
            String tokenType,
            UserProfile user
    ) {}

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(
            UserRepository userRepository,
            TenantRepository tenantRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        UserEntity user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .filter(UserEntity::isActive)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        String token = jwtService.issueToken(user);
        String tenantName = tenantRepository.findById(user.getTenantId())
                .map(TenantEntity::getName)
                .orElse("Default Tenant");

        return new LoginResponse(
                token,
                "Bearer",
                new UserProfile(
                        user.getId(),
                        user.getTenantId(),
                        tenantName,
                        user.getEmail(),
                        user.getFullName(),
                        user.getRole()
                )
        );
    }

    @GetMapping("/me")
    public UserProfile me() {
        String userId = TenantContext.requireUserId();
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("User not found"));
        String tenantName = tenantRepository.findById(user.getTenantId())
                .map(TenantEntity::getName)
                .orElse("Default Tenant");

        return new UserProfile(
                user.getId(),
                user.getTenantId(),
                tenantName,
                user.getEmail(),
                user.getFullName(),
                user.getRole()
        );
    }
}
