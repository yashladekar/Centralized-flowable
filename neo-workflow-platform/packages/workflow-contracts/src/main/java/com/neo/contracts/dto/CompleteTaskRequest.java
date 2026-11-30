package com.neo.contracts.dto;

public record CompleteTaskRequest(
        boolean approved,
        String comments,
        String decidedBy) {
}
