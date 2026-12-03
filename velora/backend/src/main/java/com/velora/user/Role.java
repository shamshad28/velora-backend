package com.velora.user;

public enum Role {
    TENANT_ADMIN, // agency owner: full control inside their own tenant
    CLIENT        // agency customer: only sees projects they were added to
}
