package com.velora.invitation;

import com.velora.auth.CurrentUser;
import com.velora.common.MailService;
import com.velora.invitation.InvitationDtos.InvitationResponse;
import com.velora.invitation.InvitationDtos.InviteCreatedResponse;
import com.velora.project.ProjectAccess;
import com.velora.tenant.Tenant;
import com.velora.tenant.TenantRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InvitationService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final InvitationRepository invitations;
    private final TenantRepository tenants;
    private final ProjectAccess access;
    private final MailService mail;

    @Value("${velora.frontend-url}")
    private String frontendUrl;

    @Transactional
    public InviteCreatedResponse invite(String projectId, String email) {
        access.require(projectId);
        String tenantId = CurrentUser.tenantId();

        Invitation inv = new Invitation();
        inv.setTenantId(tenantId);
        inv.setProjectId(projectId);
        inv.setEmail(email.trim().toLowerCase());
        inv.setToken(newToken());
        inv.setExpiresAt(Instant.now().plus(7, ChronoUnit.DAYS));
        invitations.save(inv);

        Tenant tenant = tenants.findById(tenantId).orElse(null);
        String agency = tenant != null ? tenant.getName() : "Your agency";
        String slug = tenant != null ? tenant.getSlug() : null;
        String link = slug != null && !slug.isBlank()
                ? frontendUrl + "/w/" + slug + "/accept-invite?token=" + inv.getToken()
                : frontendUrl + "/accept-invite?token=" + inv.getToken();
        String loginLink = slug != null && !slug.isBlank()
                ? frontendUrl + "/w/" + slug + "/login"
                : frontendUrl + "/login";
        mail.sendInvitation(inv.getEmail(), agency, link, loginLink);
        return new InviteCreatedResponse(inv.getId(), inv.getEmail(), inv.getExpiresAt(), link);
    }

    @Transactional(readOnly = true)
    public List<InvitationResponse> list(String projectId) {
        access.require(projectId);
        return invitations.findAllByProjectIdAndTenantIdOrderByCreatedAtDesc(projectId, CurrentUser.tenantId())
                .stream().map(InvitationResponse::from).toList();
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
