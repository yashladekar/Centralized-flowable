package com.neo.flowable.controller;

import com.neo.contracts.dto.CompleteTaskRequest;
import com.neo.contracts.dto.ProcessStatusResponse;
import com.neo.contracts.dto.StartProcessRequest;
import com.neo.contracts.dto.TaskResponse;
import com.neo.flowable.service.WorkflowFacadeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/workflows")
public class WorkflowFacadeController {

    private final WorkflowFacadeService service;

    public WorkflowFacadeController(WorkflowFacadeService service) {
        this.service = service;
    }

    @PostMapping("/start")
    public ResponseEntity<Map<String, Object>> start(@RequestBody StartProcessRequest request) {
        return ResponseEntity.ok(service.startProcess(request));
    }

    @GetMapping("/tasks")
    public ResponseEntity<List<TaskResponse>> tasks(
            @RequestParam(required = false) String tenantId,
            @RequestParam(required = false) String candidateGroup) {
        return ResponseEntity.ok(service.listTasks(tenantId, candidateGroup));
    }

    @PostMapping("/tasks/{taskId}/complete")
    public ResponseEntity<Void> complete(@PathVariable String taskId, @RequestBody CompleteTaskRequest request) {
        service.completeTask(taskId, request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/instances/{businessKey}")
    public ResponseEntity<ProcessStatusResponse> instance(@PathVariable String businessKey) {
        return ResponseEntity.ok(service.getInstanceStatus(businessKey));
    }
}
