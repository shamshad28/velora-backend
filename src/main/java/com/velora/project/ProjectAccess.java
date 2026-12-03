package com.velora.project;

import com.velora.auth.AuthUser;
import com.velora.auth.CurrentUser;
import com.velora.common.ApiException;
import com.velora.user.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * THE security gate for everything that lives inside a project (tasks, files, comments, members).
 * Every service calls require() first. It enforces two rules:
 *   1. the project must belong to the caller's tenant
 *   2. a CLIENT must also be a member of the project
 * If either fails we answer 404 (not 403) so outsiders cannot even learn that an id exists.
 */
@Component
@RequiredArgsConstructor
public class ProjectAccess {

    private final ProjectRepository projects;
    private final ProjectMemberRepository members;

    public Project require(String projectId) {
        AuthUser me = CurrentUser.get();
        Project project = projects.findByIdAndTenantId(projectId, me.tenantId())
                .orElseThrow(() -> ApiException.notFound("Project"));
        if (me.role() == Role.CLIENT && !members.existsByProjectIdAndUserIdAndTenantId(projectId, me.userId(), me.tenantId())) {
            throw ApiException.notFound("Project");
        }
        return project;
    }
}
