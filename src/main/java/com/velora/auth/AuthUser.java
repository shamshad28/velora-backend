package com.velora.auth;

import com.velora.user.Role;

/** The logged-in person, rebuilt from the JWT on every request. */
public record AuthUser(String userId, String tenantId, Role role) {}
