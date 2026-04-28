package com.loanapp.orchestrator.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    private String id;

    @Column(nullable = false)
    private String applicationId;

    @Column(nullable = false)
    private String action;

    @Column(nullable = false)
    private String agent;

    @Enumerated(EnumType.STRING)
    private ApplicationState fromState;

    @Enumerated(EnumType.STRING)
    private ApplicationState toState;

    @Column(columnDefinition = "TEXT")
    private String payload;

    @Column(nullable = false)
    private String performedBy;

    @Column(nullable = false)
    private Instant timestamp;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID().toString();
        if (timestamp == null) timestamp = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getApplicationId() { return applicationId; }
    public void setApplicationId(String applicationId) { this.applicationId = applicationId; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getAgent() { return agent; }
    public void setAgent(String agent) { this.agent = agent; }
    public ApplicationState getFromState() { return fromState; }
    public void setFromState(ApplicationState fromState) { this.fromState = fromState; }
    public ApplicationState getToState() { return toState; }
    public void setToState(ApplicationState toState) { this.toState = toState; }
    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }
    public String getPerformedBy() { return performedBy; }
    public void setPerformedBy(String performedBy) { this.performedBy = performedBy; }
    public Instant getTimestamp() { return timestamp; }
}
