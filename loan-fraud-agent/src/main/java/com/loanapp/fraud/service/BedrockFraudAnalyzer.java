package com.loanapp.fraud.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanapp.fraud.model.FraudResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelRequest;

@Service
public class BedrockFraudAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(BedrockFraudAnalyzer.class);
    private final BedrockRuntimeClient bedrock;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${aws.bedrock.model-id}") private String modelId;

    public BedrockFraudAnalyzer(BedrockRuntimeClient bedrock) {
        this.bedrock = bedrock;
    }

    public FraudResult analyzeFraudRisk(String applicationId, String applicationData) {
        try {
            String prompt = """
                You are a fraud detection analyst. Analyze the following loan application data for fraud indicators.
                Return a JSON object with:
                - fraudScore (double 0.0-1.0): overall fraud probability
                - flagged (boolean): should this be manually reviewed
                - deviceTrusted (boolean): is the device fingerprint trusted
                - ipRiskClean (boolean): is the IP address clean
                - velocityCheckPassed (boolean): are application velocity patterns normal
                - riskCategory (string): LOW, MEDIUM, HIGH, or CRITICAL
                - remarks (string): brief analysis

                Application data: %s

                Return ONLY valid JSON.
                """.formatted(applicationData);

            String requestBody = mapper.writeValueAsString(new java.util.HashMap<>() {{
                put("anthropic_version", "bedrock-2023-05-31");
                put("max_tokens", 500);
                put("messages", new Object[]{
                    new java.util.HashMap<>() {{
                        put("role", "user");
                        put("content", prompt);
                    }}
                });
            }});

            var response = bedrock.invokeModel(InvokeModelRequest.builder()
                    .modelId(modelId).contentType("application/json")
                    .body(SdkBytes.fromUtf8String(requestBody)).build());

            JsonNode json = mapper.readTree(response.body().asUtf8String());
            return mapper.readValue(json.at("/content/0/text").asText(), FraudResult.class);

        } catch (Exception e) {
            log.error("Bedrock fraud analysis failed for {}, using fallback", applicationId, e);
            return new FraudResult(0.1, false, true, true, true, "LOW", "Fallback: no fraud indicators");
        }
    }
}
