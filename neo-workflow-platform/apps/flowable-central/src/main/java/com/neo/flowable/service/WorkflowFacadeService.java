package com.neo.flowable.service;

import com.neo.contracts.dto.CompleteTaskRequest;
import com.neo.contracts.dto.ProcessStatusResponse;
import com.neo.contracts.dto.StartProcessRequest;
import com.neo.contracts.dto.TaskResponse;
import org.flowable.engine.HistoryService;
import org.flowable.engine.ManagementService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricActivityInstance;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.job.api.ExternalWorkerJob;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class WorkflowFacadeService {

    private final RuntimeService runtimeService;
    private final TaskService taskService;
    private final HistoryService historyService;
    private final ManagementService managementService;

    public WorkflowFacadeService(RuntimeService runtimeService,
                                 TaskService taskService,
                                 HistoryService historyService,
                                 ManagementService managementService) {
        this.runtimeService = runtimeService;
        this.taskService = taskService;
        this.historyService = historyService;
        this.managementService = managementService;
    }

    public Map<String, Object> startProcess(StartProcessRequest request) {
        ProcessInstance instance = runtimeService.createProcessInstanceBuilder()
                .processDefinitionKey(request.processKey())
                .businessKey(request.businessKey())
                .tenantId(request.tenantId())
                .variables(request.variables())
                .start();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("processInstanceId", instance.getId());
        result.put("businessKey", instance.getBusinessKey());
        result.put("tenantId", instance.getTenantId());
        result.put("processDefinitionId", instance.getProcessDefinitionId());
        result.put("processDefinitionKey", instance.getProcessDefinitionKey());
        return result;
    }

    public List<TaskResponse> listTasks(String tenantId, String candidateGroup) {
        TaskQuery query = taskService.createTaskQuery().active();
        if (tenantId != null && !tenantId.isBlank()) {
            query.taskTenantId(tenantId);
        }
        if (candidateGroup != null && !candidateGroup.isBlank()) {
            query.taskCandidateGroup(candidateGroup);
        }
        return query.list().stream().map(this::toTaskResponse).toList();
    }

    public void completeTask(String taskId, CompleteTaskRequest request) {
        Map<String, Object> variables = new HashMap<>();
        variables.put("approved", request.approved());
        variables.put("comments", request.comments());
        variables.put("decidedBy", request.decidedBy());
        taskService.complete(taskId, variables);
    }

    public ProcessStatusResponse getInstanceStatus(String businessKey) {
        ProcessInstance running = runtimeService.createProcessInstanceQuery()
                .processInstanceBusinessKey(businessKey)
                .orderByProcessInstanceId().desc()
                .list().stream().findFirst().orElse(null);

        String processInstanceId;
        String processDefinitionId;
        String processDefinitionKey;
        boolean ended;
        List<String> activeActivityIds = new ArrayList<>();
        List<ProcessStatusResponse.ExternalWorkerJobDto> externalJobs = new ArrayList<>();

        if (running != null) {
            processInstanceId = running.getId();
            processDefinitionId = running.getProcessDefinitionId();
            processDefinitionKey = running.getProcessDefinitionKey();
            ended = running.isEnded();
            activeActivityIds.addAll(runtimeService.getActiveActivityIds(processInstanceId));
            externalJobs.addAll(managementService.createExternalWorkerJobQuery()
                    .processInstanceId(processInstanceId)
                    .list().stream().map(this::toExternalWorkerJobDto).toList());
        } else {
            HistoricProcessInstance historic = historyService.createHistoricProcessInstanceQuery()
                    .processInstanceBusinessKey(businessKey)
                    .orderByProcessInstanceId().desc()
                    .list().stream().findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No process instance found for business key: " + businessKey));
            processInstanceId = historic.getId();
            processDefinitionId = historic.getProcessDefinitionId();
            processDefinitionKey = historic.getProcessDefinitionKey();
            ended = true;
        }

        List<ProcessStatusResponse.HistoricActivityDto> history = historyService
                .createHistoricActivityInstanceQuery()
                .processInstanceId(processInstanceId)
                .orderByHistoricActivityInstanceStartTime().asc()
                .list().stream().map(this::toHistoricActivityDto).toList();

        return new ProcessStatusResponse(
                businessKey,
                processInstanceId,
                processDefinitionId,
                processDefinitionKey,
                ended ? "COMPLETED" : "RUNNING",
                ended,
                List.copyOf(activeActivityIds),
                List.copyOf(externalJobs),
                history);
    }

    private TaskResponse toTaskResponse(Task task) {
        return new TaskResponse(
                task.getId(),
                task.getName(),
                task.getTaskDefinitionKey(),
                task.getAssignee(),
                task.getProcessInstanceId(),
                task.getTenantId(),
                task.getCreateTime());
    }

    private ProcessStatusResponse.ExternalWorkerJobDto toExternalWorkerJobDto(ExternalWorkerJob job) {
        return new ProcessStatusResponse.ExternalWorkerJobDto(
                job.getId(),
                job.getElementId(),
                job.getElementName(),
                job.getProcessInstanceId(),
                job.getTenantId(),
                job.getRetries(),
                job.getLockOwner(),
                job.getLockExpirationTime(),
                job.getCreateTime());
    }

    private ProcessStatusResponse.HistoricActivityDto toHistoricActivityDto(HistoricActivityInstance activity) {
        return new ProcessStatusResponse.HistoricActivityDto(
                activity.getActivityId(),
                activity.getActivityName(),
                activity.getActivityType(),
                activity.getStartTime(),
                activity.getEndTime(),
                activity.getAssignee(),
                activity.getTaskId());
    }
}
