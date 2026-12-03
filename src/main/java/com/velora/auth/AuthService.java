package com.velora.auth;

import com.velora.auth.AuthDtos.AcceptInviteRequest;
import com.velora.auth.AuthDtos.AuthResponse;
import com.velora.auth.AuthDtos.ForgotPasswordRequest;
import com.velora.auth.AuthDtos.LoginRequest;
import com.velora.auth.AuthDtos.MessageResponse;
import com.velora.auth.AuthDtos.RegisterRequest;
import com.velora.auth.AuthDtos.ResetPasswordRequest;
import com.velora.common.ApiException;
import com.velora.common.MailService;
import com.velora.invitation.Invitation;
import com.velora.invitation.InvitationRepository;
import com.velora.project.ProjectMember;
import com.velora.project.ProjectMemberRepository;
import com.velora.tenant.Tenant;
import com.velora.tenant.TenantRepository;
import com.velora.user.Role;
import com.velora.user.User;
import com.velora.user.UserRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final TenantRepository tenants;
    private final UserRepository users;
    private final ProjectMemberRepository members;
    private final InvitationRepository invitations;
    private final PasswordResetTokenRepository resetTokens;
    private final MailService mail;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    @Value("${velora.frontend-url}")
    private String frontendUrl;

    /** Agency signs up: creates the tenant and its first admin in one transaction. */
    @Transactional
    public AuthResponse register(RegisterRequest r) {
        if (tenants.existsBySlug(r.slug())) {
            throw ApiException.conflict("That workspace address is already taken");
        }
        Tenant tenant = new Tenant();
        tenant.setName(r.agencyName().trim());
        tenant.setSlug(r.slug());
        tenants.save(tenant);

        User admin = createUser(tenant.getId(), r.name(), r.email(), r.password(), Role.TENANT_ADMIN);
        return toResponse(admin);
    }

    /** Same error for unknown workspace, unknown email and wrong password, so nothing leaks. */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest r) {
        Tenant tenant = tenants.findBySlug(r.tenantSlug()).orElseThrow(AuthService::invalidCredentials);
        User user = users.findByTenantIdAndEmail(tenant.getId(), r.email().trim().toLowerCase())
                .orElseThrow(AuthService::invalidCredentials);
        if (!encoder.matches(r.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }
        return toResponse(user);
    }

    /** Client opens the emailed link: creates (or re-uses) their account and joins the project. */
    @Transactional
    public AuthResponse acceptInvite(AcceptInviteRequest r) {
        Invitation inv = invitations.findByToken(r.token()).orElseThrow(AuthService::badInvite);
        if (inv.getAcceptedAt() != null || inv.getExpiresAt().isBefore(Instant.now())) {
            throw badInvite();
        }

        User user = users.findByTenantIdAndEmail(inv.getTenantId(), inv.getEmail()).orElse(null);
        if (user == null) {
            user = createUser(inv.getTenantId(), r.name(), inv.getEmail(), r.password(), Role.CLIENT);
        } else if (!encoder.matches(r.password(), user.getPasswordHash())) {
            throw invalidCredentials(); // existing account: they must prove it is theirs
        }

        if (inv.getProjectId() != null
                && !members.existsByProjectIdAndUserIdAndTenantId(inv.getProjectId(), user.getId(), inv.getTenantId())) {
            ProjectMember m = new ProjectMember();
            m.setTenantId(inv.getTenantId());
            m.setProjectId(inv.getProjectId());
            m.setUserId(user.getId());
            members.save(m);
        }
        inv.setAcceptedAt(Instant.now());
        return toResponse(user);
    }

    /** Always returns 200 so callers cannot probe whether an email or workspace exists. */
    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest r) {
        tenants.findBySlug(r.tenantSlug().trim().toLowerCase()).ifPresent(tenant ->
                users.findByTenantIdAndEmail(tenant.getId(), r.email().trim().toLowerCase()).ifPresent(user -> {
                    PasswordResetToken prt = new PasswordResetToken();
                    prt.setTenantId(tenant.getId());
                    prt.setUserId(user.getId());
                    prt.setToken(newResetToken());
                    prt.setExpiresAt(Instant.now().plus(1, ChronoUnit.HOURS));
                    resetTokens.save(prt);

                    String link = frontendUrl + "/reset-password?token=" + prt.getToken();
                    mail.sendPasswordReset(user.getEmail(), tenant.getName(), link);
                }));
        return new MessageResponse("If an account matches, a password reset link has been sent.");
    }

    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest r) {
        PasswordResetToken prt = resetTokens.findByToken(r.token().trim()).orElseThrow(AuthService::badResetToken);
        if (prt.getUsedAt() != null || prt.getExpiresAt().isBefore(Instant.now())) {
            throw badResetToken();
        }
        User user = users.findByIdAndTenantId(prt.getUserId(), prt.getTenantId())
                .orElseThrow(AuthService::badResetToken);
        user.setPasswordHash(encoder.encode(r.newPassword()));
        prt.setUsedAt(Instant.now());
        return new MessageResponse("Password has been reset. You can sign in now.");
    }

    private User createUser(String tenantId, String name, String email, String rawPassword, Role role) {
        String normalized = email.trim().toLowerCase();
        if (users.findByTenantIdAndEmail(tenantId, normalized).isPresent()) {
            throw ApiException.conflict("Email is already registered in this workspace");
        }
        User u = new User();
        u.setTenantId(tenantId);
        u.setEmail(normalized);
        u.setName(name.trim());
        u.setPasswordHash(encoder.encode(rawPassword));
        u.setRole(role);
        return users.save(u);
    }

    private AuthResponse toResponse(User u) {
        return new AuthResponse(jwt.generate(u), u.getId(), u.getTenantId(), u.getName(), u.getRole());
    }

    private static String newResetToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static ApiException invalidCredentials() {
        return ApiException.unauthorized("Invalid credentials");
    }

    private static ApiException badInvite() {
        return ApiException.badRequest("This invitation is invalid or has expired");
    }

    private static ApiException badResetToken() {
        return ApiException.badRequest("This password reset link is invalid or has expired");
    }
}
