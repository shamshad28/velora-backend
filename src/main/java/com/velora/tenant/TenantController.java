package com.velora.tenant;

import com.velora.auth.CurrentUser;
import com.velora.common.ApiException;
import com.velora.tenant.TenantDtos.TenantResponse;
import com.velora.tenant.TenantDtos.UpdateTenantRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tenant")
@RequiredArgsConstructor
public class TenantController {

    private final TenantRepository tenants;

    /** The current user's own workspace (id comes from the JWT, never from the URL). */
    @GetMapping
    public TenantResponse get() {
        return TenantResponse.from(load());
    }

    @PutMapping
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    @Transactional
    public TenantResponse update(@Valid @RequestBody UpdateTenantRequest req) {
        Tenant t = load();
        t.setName(req.name().trim());
        String logo = req.logoUrl() == null || req.logoUrl().isBlank() ? null : req.logoUrl().trim();
        t.setLogoUrl(logo);
        return TenantResponse.from(t);
    }

    private Tenant load() {
        return tenants.findById(CurrentUser.tenantId()).orElseThrow(() -> ApiException.notFound("Workspace"));
    }
}
