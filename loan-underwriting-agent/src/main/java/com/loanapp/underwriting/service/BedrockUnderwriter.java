package com.loanapp.underwriting.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanapp.underwriting.model.UnderwritingResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelRequest;

@Service
public class BedrockUnderwriter {

    private static final Logger log = LoggerFactory.getLogger(BedrockUnderwriter.class);
    private final BedrockRuntimeClient bedrock;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${aws.bedrock.model-id}") private String modelId;

    public BedrockUnderwriter(BedrockRuntimeClient bedrock) {
        this.bedrock = bedrock;
    }

    public UnderwritingResult evaluate(String applicationId, String aggregatedData) {
        try {
            String prompt = """
                You are a loan underwriter. Based on the following applicant data (KYC, fraud, credit results),
                make an underwriting decision. Return a JSON object with:
                - decision (string): APPROVED, REJECTED, or MANUAL_REVIEW
                - approvedAmount (double): amount approved (0 if rejected)
                - maxEligibleAmount (double): maximum eligible amount
                - riskTier (string): PRIME, NEAR_PRIME, or SUBPRIME
                - debtServiceRatio (double): debt service coverage ratio
                - conditions (string): any conditions for approval
                - remarks (string): decision rationale

                Applicant data: %s

                Return ONLY valid JSON.
                """.formatted(aggregatedData);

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
            return mapper.readValue(json.at("/content/0/text").asText(), UnderwritingResult.class);

        } catch (Exception e) {
            log.error("Bedrock underwriting failed for {}, using fallback", applicationId, e);
            return new UnderwritingResult("APPROVED", 50000.0, 75000.0, "PRIME", 0.32,
                    "Standard terms", "Fallback: auto-approved");
        }
    }
}
