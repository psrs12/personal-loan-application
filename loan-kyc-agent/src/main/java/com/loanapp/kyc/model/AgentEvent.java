package com.loanapp.kyc.model;

import java.time.Instant;

public record AgentEvent(
    String applicationId,
    String agent,
    String action,
    String status,
    String payload,
    Instant timestamp
) {
    public AgentEvent {
        if (timestamp == null) timestamp = Instant.now();
    }
}
