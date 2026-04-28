package com.loanapp.orchestrator.service;

import com.loanapp.orchestrator.event.AgentEvent;
import com.loanapp.orchestrator.model.ApplicationState;
import com.loanapp.orchestrator.model.LoanApplication;
import com.loanapp.orchestrator.statemachine.StateTransitions;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Service
public class OrchestratorService {

    private static final Logger log = LoggerFactory.getLogger(OrchestratorService.class);

    private final EntityManager em;
    private final KafkaTemplate<String, Object> kafka;
    private final AuditService auditService;

    private static final Map<String, String> AGENT_REQUEST_TOPICS = Map.of(
        "kyc", "loan.kyc.request",
        "document", "loan.document.request",
        "fraud", "loan.fraud.request",
        "credit", "loan.credit.request",
        "underwriting", "loan.underwriting.request",
        "pricing", "loan.pricing.request",
        "notification", "loan.notification.request"
    );

    public OrchestratorService(EntityManager em, KafkaTemplate<String, Object> kafka, AuditService auditService) {
        this.em = em;
        this.kafka = kafka;
        this.auditService = auditService;
    }

    @Transactional
    public LoanApplication initiate(String applicantId, Double amount, String currency, Integer tenureMonths) {
        var app = new LoanApplication();
        app.setApplicantId(applicantId);
        app.setRequestedAmount(amount);
        app.setCurrency(currency);
        app.setTenureMonths(tenureMonths);
        app.setState(ApplicationState.INITIATED);
        em.persist(app);

        auditService.log(app.getId(), "APPLICATION_INITIATED", "orchestrator",
                null, ApplicationState.INITIATED, null);

        advanceToNextAgent(app);
        return app;
    }

    @Transactional
    public void handleAgentResponse(AgentEvent event) {
        var app = em.find(LoanApplication.class, event.applicationId());
        if (app == null) {
            log.error("Application not found: {}", event.applicationId());
            return;
        }

        ApplicationState previousState = app.getState();

        if ("FAILURE".equals(event.status())) {
            handleFailure(app, event);
            return;
        }

        // Store agent result
        storeAgentResult(app, event);

        // Transition to completed state for current agent
        ApplicationState completedState = completedStateFor(event.agent());
        if (completedState == null || !StateTransitions.isValid(previousState, completedState)) {
            log.error("Invalid transition from {} for agent {}", previousState, event.agent());
            return;
        }

        app.setState(completedState);
        em.merge(app);

        auditService.log(app.getId(), "AGENT_COMPLETED", event.agent(),
                previousState, completedState, event.payload());

        // Notify applicant of progress
        notifyProgress(app);

        // Advance to next agent
        advanceToNextAgent(app);
    }

    private void advanceToNextAgent(LoanApplication app) {
        ApplicationState nextState = StateTransitions.nextPendingState(app.getState());
        if (nextState == null) {
            log.info("Application {} reached terminal state: {}", app.getId(), app.getState());
            return;
        }

        String agent = StateTransitions.agentForState(nextState);
        if (agent == null) return;

        ApplicationState previousState = app.getState();
        app.setState(nextState);
        em.merge(app);

        auditService.log(app.getId(), "DISPATCHING_TO_AGENT", agent,
                previousState, nextState, null);

        // Dispatch to agent via Kafka
        String topic = AGENT_REQUEST_TOPICS.get(agent);
        if (topic != null) {
            var request = new AgentEvent(app.getId(), agent, "PROCESS", "PENDING", null, Instant.now());
            kafka.send(topic, app.getId(), request);
            log.info("Dispatched application {} to agent {} on topic {}", app.getId(), agent, topic);
        }
    }

    private void handleFailure(LoanApplication app, AgentEvent event) {
        ApplicationState prev = app.getState();
        // Fraud/credit/underwriting failures = rejection; others = error
        boolean isRejection = "fraud".equals(event.agent())
                || "credit".equals(event.agent())
                || "underwriting".equals(event.agent());

        ApplicationState newState = isRejection ? ApplicationState.REJECTED : ApplicationState.ERROR;
        app.setState(newState);
        app.setErrorReason(event.payload());
        em.merge(app);

        auditService.log(app.getId(), isRejection ? "APPLICATION_REJECTED" : "AGENT_ERROR",
                event.agent(), prev, newState, event.payload());

        notifyProgress(app);
    }

    private void notifyProgress(LoanApplication app) {
        var notification = new AgentEvent(app.getId(), "notification",
                "STATUS_UPDATE", app.getState().name(), null, Instant.now());
        kafka.send("loan.notification.request", app.getId(), notification);
    }

    private void storeAgentResult(LoanApplication app, AgentEvent event) {
        switch (event.agent()) {
            case "kyc" -> app.setKycResult(event.payload());
            case "fraud" -> app.setFraudResult(event.payload());
            case "credit" -> app.setCreditResult(event.payload());
            case "underwriting" -> app.setUnderwritingResult(event.payload());
            case "pricing" -> app.setPricingResult(event.payload());
        }
    }

    private ApplicationState completedStateFor(String agent) {
        return switch (agent) {
            case "kyc" -> ApplicationState.KYC_COMPLETED;
            case "document" -> ApplicationState.DOCUMENT_COMPLETED;
            case "fraud" -> ApplicationState.FRAUD_CHECK_COMPLETED;
            case "credit" -> ApplicationState.CREDIT_CHECK_COMPLETED;
            case "underwriting" -> ApplicationState.UNDERWRITING_COMPLETED;
            case "pricing" -> ApplicationState.OFFER_GENERATED;
            default -> null;
        };
    }

    public LoanApplication getApplication(String id) {
        return em.find(LoanApplication.class, id);
    }
}
