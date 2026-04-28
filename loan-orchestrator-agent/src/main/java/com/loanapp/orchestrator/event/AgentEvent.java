package com.loanapp.orchestrator.event;

import java.time.Instant;

public record AgentEvent(
    String applicationId,
    String agent,
    String action,
    String status,  // SUCCESS, FAILURE, PENDING
    String payload,
    Instant timestamp
) {
    public AgentEvent {
        if (timestamp == null) timestamp = Instant.now();
    }
}
