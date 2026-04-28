package com.loanapp.credit.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanapp.credit.model.AgentEvent;
import com.loanapp.credit.model.CreditResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class CreditService {

    private static final Logger log = LoggerFactory.getLogger(CreditService.class);
    private static final int MIN_CREDIT_SCORE = 600;
    private final KafkaTemplate<String, Object> kafka;
    private final ObjectMapper mapper = new ObjectMapper();

    public CreditService(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @KafkaListener(topics = "loan.credit.request", groupId = "credit-agent-group")
    public void processCreditCheck(AgentEvent event) {
        log.info("Running credit check for application: {}", event.applicationId());

        try {
            // TODO: Integrate with credit bureau APIs (Experian, Equifax, TransUnion)
            CreditResult result = new CreditResult(
                720, "Experian", 2, 15000.0, 0.28, true, "A", "Good credit standing"
            );

            boolean passed = result.creditScore() >= MIN_CREDIT_SCORE && result.eligible();
            String payload = mapper.writeValueAsString(result);

            kafka.send("loan.credit.response", event.applicationId(),
                    new AgentEvent(event.applicationId(), "credit", "CREDIT_CHECK",
                            passed ? "SUCCESS" : "FAILURE", payload, Instant.now()));

        } catch (Exception e) {
            log.error("Credit check failed for: {}", event.applicationId(), e);
            kafka.send("loan.credit.response", event.applicationId(),
                    new AgentEvent(event.applicationId(), "credit", "CREDIT_CHECK",
                            "FAILURE", e.getMessage(), Instant.now()));
        }
    }
}
