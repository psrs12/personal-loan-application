package com.loanapp.pricing.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanapp.pricing.model.AgentEvent;
import com.loanapp.pricing.model.PricingResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class PricingService {

    private static final Logger log = LoggerFactory.getLogger(PricingService.class);
    private final KafkaTemplate<String, Object> kafka;
    private final ObjectMapper mapper = new ObjectMapper();

    public PricingService(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @KafkaListener(topics = "loan.pricing.request", groupId = "pricing-agent-group")
    public void processPricing(AgentEvent event) {
        log.info("Generating pricing for application: {}", event.applicationId());

        try {
            // TODO: Pull approved amount and tenure from underwriting result
            double amount = 50000.0;
            int tenure = 36;
            double annualRate = 8.5;

            double monthlyRate = annualRate / 100 / 12;
            double emi = (amount * monthlyRate * Math.pow(1 + monthlyRate, tenure))
                       / (Math.pow(1 + monthlyRate, tenure) - 1);
            double totalRepayment = emi * tenure;

            PricingResult result = new PricingResult(
                annualRate, Math.round(emi * 100.0) / 100.0,
                Math.round(totalRepayment * 100.0) / 100.0,
                Math.round((totalRepayment - amount) * 100.0) / 100.0,
                amount * 0.01, // 1% processing fee
                tenure, amount,
                Instant.now().plus(7, ChronoUnit.DAYS).toString(),
                "Offer valid for 7 days"
            );

            String payload = mapper.writeValueAsString(result);
            kafka.send("loan.pricing.response", event.applicationId(),
                    new AgentEvent(event.applicationId(), "pricing", "PRICING",
                            "SUCCESS", payload, Instant.now()));

        } catch (Exception e) {
            log.error("Pricing failed for: {}", event.applicationId(), e);
            kafka.send("loan.pricing.response", event.applicationId(),
                    new AgentEvent(event.applicationId(), "pricing", "PRICING",
                            "FAILURE", e.getMessage(), Instant.now()));
        }
    }
}
