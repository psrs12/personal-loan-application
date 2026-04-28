package com.loanapp.fraud.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanapp.fraud.model.AgentEvent;
import com.loanapp.fraud.model.FraudResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class FraudService {

    private static final Logger log = LoggerFactory.getLogger(FraudService.class);
    private static final double FRAUD_THRESHOLD = 0.7;
    private final KafkaTemplate<String, Object> kafka;
    private final BedrockFraudAnalyzer bedrockAnalyzer;
    private final ObjectMapper mapper = new ObjectMapper();

    public FraudService(KafkaTemplate<String, Object> kafka, BedrockFraudAnalyzer bedrockAnalyzer) {
        this.kafka = kafka;
        this.bedrockAnalyzer = bedrockAnalyzer;
    }

    @KafkaListener(topics = "loan.fraud.request", groupId = "fraud-agent-group")
    public void processFraudCheck(AgentEvent event) {
        log.info("Running fraud check for application: {}", event.applicationId());

        try {
            FraudResult result = bedrockAnalyzer.analyzeFraudRisk(
                    event.applicationId(), event.payload() != null ? event.payload() : "{}");

            boolean passed = result.fraudScore() < FRAUD_THRESHOLD && !result.flagged();
            String payload = mapper.writeValueAsString(result);

            kafka.send("loan.fraud.response", event.applicationId(),
                    new AgentEvent(event.applicationId(), "fraud", "FRAUD_CHECK",
                            passed ? "SUCCESS" : "FAILURE", payload, Instant.now()));

        } catch (Exception e) {
            log.error("Fraud check failed for: {}", event.applicationId(), e);
            kafka.send("loan.fraud.response", event.applicationId(),
                    new AgentEvent(event.applicationId(), "fraud", "FRAUD_CHECK",
                            "FAILURE", e.getMessage(), Instant.now()));
        }
    }
}
