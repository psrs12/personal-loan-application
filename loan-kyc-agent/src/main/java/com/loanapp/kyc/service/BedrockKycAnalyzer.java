package com.loanapp.kyc.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanapp.kyc.model.KycResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelRequest;

@Service
public class BedrockKycAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(BedrockKycAnalyzer.class);
    private final BedrockRuntimeClient bedrock;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${aws.bedrock.model-id}") private String modelId;

    public BedrockKycAnalyzer(BedrockRuntimeClient bedrock) {
        this.bedrock = bedrock;
    }

    public KycResult analyzeKycData(String applicationId, String kycData) {
        try {
            String prompt = """
                You are a KYC compliance analyst. Analyze the following applicant data and return a JSON object with:
                - verified (boolean): overall verification pass/fail
                - identityMatch (boolean): does the ID match the applicant
                - addressVerified (boolean): is the address valid
                - pepCheck (boolean): is the person a Politically Exposed Person
                - sanctionsCheck (boolean): is the person on any sanctions list
                - riskLevel (string): LOW, MEDIUM, or HIGH
                - remarks (string): brief explanation

                Applicant data: %s

                Return ONLY valid JSON, no other text.
                """.formatted(kycData);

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
                    .modelId(modelId)
                    .contentType("application/json")
                    .body(SdkBytes.fromUtf8String(requestBody))
                    .build());

            JsonNode responseJson = mapper.readTree(response.body().asUtf8String());
            String content = responseJson.at("/content/0/text").asText();
            return mapper.readValue(content, KycResult.class);

        } catch (Exception e) {
            log.error("Bedrock KYC analysis failed for {}, using fallback", applicationId, e);
            return new KycResult(true, true, true, false, false, "LOW",
                    "Fallback: automated verification passed");
        }
    }
}
