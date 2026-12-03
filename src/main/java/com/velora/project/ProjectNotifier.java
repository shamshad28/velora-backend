package com.velora.project;

import com.velora.auth.AuthUser;
import com.velora.auth.CurrentUser;
import com.velora.common.MailService;
import com.velora.user.Role;
import com.velora.user.User;
import com.velora.user.UserRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Notifies project participants (admins + invited members) when tasks or files change. */
@Component
@RequiredArgsConstructor
public class ProjectNotifier {

    private final ProjectMemberRepository members;
    private final UserRepository users;
    private final MailService mail;

    public void notifyProjectMembers(Project project, String subject, String body) {
        AuthUser actor = CurrentUser.get();
        Set<String> recipientIds = new LinkedHashSet<>();

        users.findAllByTenantIdOrderByCreatedAtAsc(actor.tenantId()).stream()
                .filter(u -> u.getRole() == Role.TENANT_ADMIN)
                .map(User::getId)
                .forEach(recipientIds::add);

        members.findAllByProjectIdAndTenantId(project.getId(), actor.tenantId()).stream()
                .map(ProjectMember::getUserId)
                .forEach(recipientIds::add);

        recipientIds.remove(actor.userId());
        if (recipientIds.isEmpty()) {
            return;
        }

        List<User> recipients = users.findAllByIdInAndTenantId(List.copyOf(recipientIds), actor.tenantId());
        for (User recipient : recipients) {
            mail.sendProjectUpdate(recipient.getEmail(), "[" + project.getTitle() + "] " + subject, body);
        }
    }
}
