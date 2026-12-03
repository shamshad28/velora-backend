package com.velora.auth;

import com.velora.user.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(max = 150) String agencyName,
            @NotBlank @Size(min = 3, max = 60) @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$", message = "use lowercase letters, numbers and single hyphens") String slug,
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 8, max = 72) String password) {}

    public record LoginRequest(
            @NotBlank String tenantSlug, @NotBlank @Email String email, @NotBlank String password) {}

    public record AcceptInviteRequest(
            @NotBlank String token,
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(min = 8, max = 72) String password) {}

    public record ForgotPasswordRequest(@NotBlank String tenantSlug, @NotBlank @Email String email) {}

    public record ResetPasswordRequest(
            @NotBlank String token,
            @NotBlank @Size(min = 8, max = 72) String newPassword) {}

    public record MessageResponse(String message) {}

    public record AuthResponse(String token, String userId, String tenantId, String name, Role role) {}
}
