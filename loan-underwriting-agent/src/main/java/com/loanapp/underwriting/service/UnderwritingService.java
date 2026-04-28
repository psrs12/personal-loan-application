package com.loanapp.underwriting.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanapp.underwriting.model.AgentEvent;
import com.loanapp.underwriting.model.UnderwritingResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class UnderwritingService {

    private static final Logger log = LoggerFactory.getLogger(UnderwritingService.class);
    private final KafkaTemplate<String, Object> kafka;
    private final BedrockUnderwriter bedrockUnderwriter;
    private final ObjectMapper mapper = new ObjectMapper();

    public UnderwritingService(KafkaTemplate<String, Object> kafka, BedrockUnderwriter bedrockUnderwriter) {
        this.kafka = kafka;
        this.bedrockUnderwriter = bedrockUnderwriter;
    }

    @KafkaListener(topics = "loan.underwriting.request", groupId = "underwriting-agent-group")
    public void processUnderwriting(AgentEvent event) {
        log.info("Running underwriting for application: {}", event.applicationId());

        try {
            UnderwritingResult result = bedrockUnderwriter.evaluate(
                    event.applicationId(), event.payload() != null ? event.payload() : "{}");

            boolean approved = "APPROVED".equals(result.decision());
            String payload = mapper.writeValueAsString(result);

            kafka.send("loan.underwriting.response", event.applicationId(),
                    new AgentEvent(event.applicationId(), "underwriting", "UNDERWRITING",
                            approved ? "SUCCESS" : "FAILURE", payload, Instant.now()));

        } catch (Exception e) {
            log.error("Underwriting failed for: {}", event.applicationId(), e);
            kafka.send("loan.underwriting.response", event.applicationId(),
                    new AgentEvent(event.applicationId(), "underwriting", "UNDERWRITING",
                            "FAILURE", e.getMessage(), Instant.now()));
        }
    }
}
