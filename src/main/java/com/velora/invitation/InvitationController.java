package com.velora.invitation;

import com.velora.invitation.InvitationDtos.InvitationResponse;
import com.velora.invitation.InvitationDtos.InviteCreatedResponse;
import com.velora.invitation.InvitationDtos.InviteRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects/{projectId}/invitations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('TENANT_ADMIN')")
public class InvitationController {

    private final InvitationService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InviteCreatedResponse invite(@PathVariable String projectId, @Valid @RequestBody InviteRequest req) {
        return service.invite(projectId, req.email());
    }

    @GetMapping
    public List<InvitationResponse> list(@PathVariable String projectId) {
        return service.list(projectId);
    }
}
