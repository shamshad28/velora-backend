package com.velora.auth;

import com.velora.common.ApiException;
import com.velora.user.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** One place to ask "who is calling?". Services use this instead of trusting request data. */
public final class CurrentUser {

    private CurrentUser() {}

    public static AuthUser get() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !(a.getPrincipal() instanceof AuthUser u)) {
            throw ApiException.unauthorized("Not authenticated");
        }
        return u;
    }

    public static String tenantId() {
        return get().tenantId();
    }

    public static boolean isAdmin() {
        return get().role() == Role.TENANT_ADMIN;
    }
}
