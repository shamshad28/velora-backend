package com.velora.project;

import com.velora.auth.AuthUser;
import com.velora.auth.CurrentUser;
import com.velora.common.ApiException;
import com.velora.file.FileRecord;
import com.velora.file.FileRepository;
import com.velora.file.StorageService;
import com.velora.project.ProjectDtos.MemberResponse;
import com.velora.project.ProjectDtos.ProjectRequest;
import com.velora.project.ProjectDtos.ProjectResponse;
import com.velora.user.User;
import com.velora.user.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private final ProjectRepository projects;
    private final ProjectMemberRepository members;
    private final UserRepository users;
    private final FileRepository files;
    private final StorageService storage;
    private final ProjectAccess access;

    @Transactional
    public ProjectResponse create(ProjectRequest req) {
        Project p = new Project();
        p.setTenantId(CurrentUser.tenantId());
        p.setTitle(req.title().trim());
        p.setDescription(req.description());
        return ProjectResponse.from(projects.save(p));
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> list() {
        AuthUser me = CurrentUser.get();
        List<Project> found = CurrentUser.isAdmin()
                ? projects.findAllByTenantIdOrderByCreatedAtDesc(me.tenantId())
                : projects.findForMember(me.tenantId(), me.userId());
        return found.stream().map(ProjectResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse get(String id) {
        return ProjectResponse.from(access.require(id));
    }

    @Transactional
    public ProjectResponse update(String id, ProjectRequest req) {
        Project p = access.require(id);
        p.setTitle(req.title().trim());
        p.setDescription(req.description());
        return ProjectResponse.from(p);
    }

    @Transactional
    public void delete(String id) {
        Project project = access.require(id);
        List<String> storageKeys = files.findAllByProjectIdAndTenantIdOrderByCreatedAtDesc(id, CurrentUser.tenantId())
                .stream()
                .map(FileRecord::getStorageKey)
                .toList();
        projects.delete(project); // tasks, files rows, comments, members cascade in the DB
        storageKeys.forEach(storage::delete);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> members(String id) {
        access.require(id);
        String tenantId = CurrentUser.tenantId();
        List<ProjectMember> rows = members.findAllByProjectIdAndTenantId(id, tenantId);
        Map<String, User> byId = users.findAllByIdInAndTenantId(rows.stream().map(ProjectMember::getUserId).toList(), tenantId)
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        return rows.stream()
                .filter(m -> byId.containsKey(m.getUserId()))
                .map(m -> new MemberResponse(m.getUserId(), byId.get(m.getUserId()).getName(), byId.get(m.getUserId()).getEmail()))
                .toList();
    }

    @Transactional
    public void removeMember(String id, String userId) {
        access.require(id);
        if (members.deleteByProjectIdAndUserIdAndTenantId(id, userId, CurrentUser.tenantId()) == 0) {
            throw ApiException.notFound("Member");
        }
    }
}
