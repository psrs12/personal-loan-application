package com.loanapp.orchestrator.service;

import com.loanapp.orchestrator.event.AgentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class AgentResponseListener {

    private static final Logger log = LoggerFactory.getLogger(AgentResponseListener.class);
    private final OrchestratorService orchestrator;

    public AgentResponseListener(OrchestratorService orchestrator) {
        this.orchestrator = orchestrator;
    }

    @KafkaListener(topics = "${kafka.topics.kyc-response}")
    public void onKycResponse(AgentEvent event) { handle(event); }

    @KafkaListener(topics = "${kafka.topics.document-response}")
    public void onDocumentResponse(AgentEvent event) { handle(event); }

    @KafkaListener(topics = "${kafka.topics.fraud-response}")
    public void onFraudResponse(AgentEvent event) { handle(event); }

    @KafkaListener(topics = "${kafka.topics.credit-response}")
    public void onCreditResponse(AgentEvent event) { handle(event); }

    @KafkaListener(topics = "${kafka.topics.underwriting-response}")
    public void onUnderwritingResponse(AgentEvent event) { handle(event); }

    @KafkaListener(topics = "${kafka.topics.pricing-response}")
    public void onPricingResponse(AgentEvent event) { handle(event); }

    private void handle(AgentEvent event) {
        log.info("Received response from agent={} for application={} status={}",
                event.agent(), event.applicationId(), event.status());
        orchestrator.handleAgentResponse(event);
    }
}
