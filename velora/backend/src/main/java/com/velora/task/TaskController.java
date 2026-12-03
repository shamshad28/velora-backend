package com.velora.task;

import com.velora.task.TaskDtos.CreateTaskRequest;
import com.velora.task.TaskDtos.TaskResponse;
import com.velora.task.TaskDtos.UpdateTaskRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects/{projectId}/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public TaskResponse create(@PathVariable String projectId, @Valid @RequestBody CreateTaskRequest req) {
        return service.create(projectId, req);
    }

    @GetMapping
    public List<TaskResponse> list(@PathVariable String projectId) {
        return service.list(projectId);
    }

    @PutMapping("/{taskId}")
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public TaskResponse update(@PathVariable String projectId, @PathVariable String taskId,
                               @Valid @RequestBody UpdateTaskRequest req) {
        return service.update(projectId, taskId, req);
    }

    @DeleteMapping("/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('TENANT_ADMIN')")
    public void delete(@PathVariable String projectId, @PathVariable String taskId) {
        service.delete(projectId, taskId);
    }
}
