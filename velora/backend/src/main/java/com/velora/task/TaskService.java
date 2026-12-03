package com.velora.task;

import com.velora.auth.CurrentUser;
import com.velora.common.ApiException;
import com.velora.project.ProjectAccess;
import com.velora.task.TaskDtos.CreateTaskRequest;
import com.velora.task.TaskDtos.TaskResponse;
import com.velora.task.TaskDtos.UpdateTaskRequest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository tasks;
    private final ProjectAccess access;

    @Transactional
    public TaskResponse create(String projectId, CreateTaskRequest req) {
        access.require(projectId);
        Task t = new Task();
        t.setTenantId(CurrentUser.tenantId());
        t.setProjectId(projectId);
        t.setTitle(req.title().trim());
        return TaskResponse.from(tasks.save(t));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> list(String projectId) {
        access.require(projectId);
        return tasks.findAllByProjectIdAndTenantIdOrderByCreatedAtAsc(projectId, CurrentUser.tenantId())
                .stream().map(TaskResponse::from).toList();
    }

    @Transactional
    public TaskResponse update(String projectId, String taskId, UpdateTaskRequest req) {
        access.require(projectId);
        Task t = find(projectId, taskId);
        t.setTitle(req.title().trim());
        t.setStatus(req.status());
        return TaskResponse.from(t);
    }

    @Transactional
    public void delete(String projectId, String taskId) {
        access.require(projectId);
        tasks.delete(find(projectId, taskId));
    }

    private Task find(String projectId, String taskId) {
        return tasks.findByIdAndProjectIdAndTenantId(taskId, projectId, CurrentUser.tenantId())
                .orElseThrow(() -> ApiException.notFound("Task"));
    }
}
