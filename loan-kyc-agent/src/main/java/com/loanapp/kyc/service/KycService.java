package com.loanapp.kyc.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanapp.kyc.model.AgentEvent;
import com.loanapp.kyc.model.KycResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class KycService {

    private static final Logger log = LoggerFactory.getLogger(KycService.class);
    private final KafkaTemplate<String, Object> kafka;
    private final BedrockKycAnalyzer bedrockAnalyzer;
    private final ObjectMapper mapper = new ObjectMapper();

    public KycService(KafkaTemplate<String, Object> kafka, BedrockKycAnalyzer bedrockAnalyzer) {
        this.kafka = kafka;
        this.bedrockAnalyzer = bedrockAnalyzer;
    }

    @KafkaListener(topics = "loan.kyc.request", groupId = "kyc-agent-group")
    public void processKycRequest(AgentEvent event) {
        log.info("Processing KYC for application: {}", event.applicationId());

        try {
            KycResult result = performKycVerification(event.applicationId());

            String status = result.verified() ? "SUCCESS" : "FAILURE";
            String payload = mapper.writeValueAsString(result);

            var response = new AgentEvent(event.applicationId(), "kyc", "KYC_VERIFICATION",
                    status, payload, Instant.now());

            kafka.send("loan.kyc.response", event.applicationId(), response);
            log.info("KYC {} for application: {}", status, event.applicationId());

        } catch (Exception e) {
            log.error("KYC processing failed for application: {}", event.applicationId(), e);
            var errorResponse = new AgentEvent(event.applicationId(), "kyc", "KYC_VERIFICATION",
                    "FAILURE", "KYC processing error: " + e.getMessage(), Instant.now());
            kafka.send("loan.kyc.response", event.applicationId(), errorResponse);
        }
    }

    private KycResult performKycVerification(String applicationId) {
        // Use Bedrock AI for KYC analysis when applicant data is available
        // Falls back to automated pass if Bedrock is unavailable
        return bedrockAnalyzer.analyzeKycData(applicationId,
                "{\"applicationId\": \"" + applicationId + "\"}");
    }
}
