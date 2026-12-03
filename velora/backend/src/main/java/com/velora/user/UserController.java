package com.velora.user;

import com.velora.auth.AuthUser;
import com.velora.auth.CurrentUser;
import com.velora.common.ApiException;
import com.velora.user.UserDtos.UserResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository users;

    @GetMapping("/me")
    public UserResponse me() {
        AuthUser me = CurrentUser.get();
        return users.findByIdAndTenantId(me.userId(), me.tenantId())
                .map(UserResponse::from)
                .orElseThrow(() -> ApiException.notFound("User"));
    }

    @GetMapping
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public List<UserResponse> list() {
        return users.findAllByTenantIdOrderByCreatedAtAsc(CurrentUser.tenantId()).stream()
                .map(UserResponse::from)
                .toList();
    }
}
