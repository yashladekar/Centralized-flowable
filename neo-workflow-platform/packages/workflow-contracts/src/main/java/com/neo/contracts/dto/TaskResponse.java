package com.neo.contracts.dto;

import java.util.Date;

public record TaskResponse(
        String id,
        String name,
        String taskDefinitionKey,
        String assignee,
        String processInstanceId,
        String tenantId,
        Date createTime) {
}
