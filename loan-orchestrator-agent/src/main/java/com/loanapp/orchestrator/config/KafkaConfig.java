package com.loanapp.orchestrator.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Value("${kafka.topics.kyc-request}") private String kycRequest;
    @Value("${kafka.topics.kyc-response}") private String kycResponse;
    @Value("${kafka.topics.document-request}") private String docRequest;
    @Value("${kafka.topics.document-response}") private String docResponse;
    @Value("${kafka.topics.fraud-request}") private String fraudRequest;
    @Value("${kafka.topics.fraud-response}") private String fraudResponse;
    @Value("${kafka.topics.credit-request}") private String creditRequest;
    @Value("${kafka.topics.credit-response}") private String creditResponse;
    @Value("${kafka.topics.underwriting-request}") private String uwRequest;
    @Value("${kafka.topics.underwriting-response}") private String uwResponse;
    @Value("${kafka.topics.pricing-request}") private String pricingRequest;
    @Value("${kafka.topics.pricing-response}") private String pricingResponse;
    @Value("${kafka.topics.notification-request}") private String notificationRequest;
    @Value("${kafka.topics.audit}") private String audit;

    private NewTopic topic(String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }

    @Bean NewTopic kycRequestTopic() { return topic(kycRequest); }
    @Bean NewTopic kycResponseTopic() { return topic(kycResponse); }
    @Bean NewTopic docRequestTopic() { return topic(docRequest); }
    @Bean NewTopic docResponseTopic() { return topic(docResponse); }
    @Bean NewTopic fraudRequestTopic() { return topic(fraudRequest); }
    @Bean NewTopic fraudResponseTopic() { return topic(fraudResponse); }
    @Bean NewTopic creditRequestTopic() { return topic(creditRequest); }
    @Bean NewTopic creditResponseTopic() { return topic(creditResponse); }
    @Bean NewTopic uwRequestTopic() { return topic(uwRequest); }
    @Bean NewTopic uwResponseTopic() { return topic(uwResponse); }
    @Bean NewTopic pricingRequestTopic() { return topic(pricingRequest); }
    @Bean NewTopic pricingResponseTopic() { return topic(pricingResponse); }
    @Bean NewTopic notificationTopic() { return topic(notificationRequest); }
    @Bean NewTopic auditTopic() { return topic(audit); }
}
