package com.neo.contracts.dto;

import java.util.Date;
import java.util.List;

public record ProcessStatusResponse(
        String businessKey,
        String processInstanceId,
        String processDefinitionId,
        String processDefinitionKey,
        String status,
        boolean ended,
        List<String> activeActivityIds,
        List<ExternalWorkerJobDto> activeExternalJobs,
        List<HistoricActivityDto> history) {

    public record ExternalWorkerJobDto(
            String id,
            String elementId,
            String elementName,
            String processInstanceId,
            String tenantId,
            int retries,
            String lockOwner,
            Date lockExpirationTime,
            Date createTime) {
    }

    public record HistoricActivityDto(
            String activityId,
            String activityName,
            String activityType,
            Date startTime,
            Date endTime,
            String assignee,
            String taskId) {
    }
}
