package com.neo.contracts.dto;

import java.util.Map;

public record StartProcessRequest(
        String processKey,
        String tenantId,
        String businessKey,
        Map<String, Object> variables) {
}
