package com.velora.tenant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class TenantDtos {

    private TenantDtos() {}

    public record UpdateTenantRequest(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 500) @Pattern(regexp = "^$|^https?://\\S+$", message = "must be an http(s) URL") String logoUrl) {}

    public record TenantResponse(String id, String name, String slug, String logoUrl) {
        public static TenantResponse from(Tenant t) {
            return new TenantResponse(t.getId(), t.getName(), t.getSlug(), t.getLogoUrl());
        }
    }

    public record PublicTenantResponse(String name, String logoUrl) {
        private static final PublicTenantResponse GENERIC = new PublicTenantResponse("Velora", null);

        public static PublicTenantResponse from(Tenant t) {
            return new PublicTenantResponse(t.getName(), t.getLogoUrl());
        }

        public static PublicTenantResponse generic() {
            return GENERIC;
        }
    }
}
