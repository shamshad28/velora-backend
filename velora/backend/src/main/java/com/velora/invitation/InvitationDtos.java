package com.velora.invitation;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public final class InvitationDtos {

    private InvitationDtos() {}

    public record InviteRequest(@NotBlank @Email String email) {}

    /** Returned only when an invitation is created, so the admin can also share the link manually. */
    public record InviteCreatedResponse(String id, String email, Instant expiresAt, String inviteLink) {}

    /** Listing never exposes the token. */
    public record InvitationResponse(String id, String email, Instant expiresAt, boolean accepted) {
        public static InvitationResponse from(Invitation i) {
            return new InvitationResponse(i.getId(), i.getEmail(), i.getExpiresAt(), i.getAcceptedAt() != null);
        }
    }
}
