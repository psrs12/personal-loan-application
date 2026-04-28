package com.loanapp.conversational.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanapp.conversational.model.ConversationSession;
import com.loanapp.conversational.model.ConversationSession.ConversationState;
import com.loanapp.conversational.model.ConversationSession.ChatMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.InvokeModelRequest;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ConversationService {

    private final BedrockRuntimeClient bedrock;
    private final RestClient orchestratorClient;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, ConversationSession> sessions = new ConcurrentHashMap<>();

    @Value("${aws.bedrock.model-id}") private String modelId;

    public ConversationService(BedrockRuntimeClient bedrock, RestClient orchestratorClient) {
        this.bedrock = bedrock;
        this.orchestratorClient = orchestratorClient;
    }

    public ConversationSession getOrCreateSession(String sessionId, String channel) {
        return sessions.computeIfAbsent(sessionId, id -> {
            var s = new ConversationSession();
            s.setSessionId(id);
            s.setChannel(channel);
            return s;
        });
    }

    public String processMessage(String sessionId, String userMessage) {
        var session = sessions.get(sessionId);
        if (session == null) return "Session not found. Please start a new conversation.";

        session.getHistory().add(new ChatMessage("user", userMessage));

        String response = routeByState(session, userMessage);

        session.getHistory().add(new ChatMessage("assistant", response));
        return response;
    }

    private String routeByState(ConversationSession session, String input) {
        var data = session.getCollectedData();

        return switch (session.getState()) {
            case GREETING -> {
                session.setState(ConversationState.COLLECTING_NAME);
                yield "Welcome! I'll help you apply for a personal loan. What is your full name?";
            }
            case COLLECTING_NAME -> {
                data.setFullName(input.trim());
                session.setState(ConversationState.COLLECTING_AMOUNT);
                yield "Thanks, " + data.getFullName() + ". How much would you like to borrow?";
            }
            case COLLECTING_AMOUNT -> {
                try {
                    data.setRequestedAmount(Double.parseDouble(input.replaceAll("[^\\d.]", "")));
                    session.setState(ConversationState.COLLECTING_CURRENCY);
                    yield "What currency? (e.g., USD, EUR, GBP)";
                } catch (NumberFormatException e) {
                    yield "Please enter a valid amount (e.g., 50000).";
                }
            }
            case COLLECTING_CURRENCY -> {
                data.setCurrency(input.trim().toUpperCase());
                session.setState(ConversationState.COLLECTING_TENURE);
                yield "Over how many months would you like to repay? (e.g., 12, 24, 36, 60)";
            }
            case COLLECTING_TENURE -> {
                try {
                    data.setTenureMonths(Integer.parseInt(input.trim()));
                    session.setState(ConversationState.COLLECTING_INCOME);
                    yield "What is your monthly income?";
                } catch (NumberFormatException e) {
                    yield "Please enter a valid number of months.";
                }
            }
            case COLLECTING_INCOME -> {
                try {
                    data.setMonthlyIncome(Double.parseDouble(input.replaceAll("[^\\d.]", "")));
                    session.setState(ConversationState.COLLECTING_EMPLOYMENT);
                    yield "What is your employment type? (Salaried, Self-Employed, Business Owner, Other)";
                } catch (NumberFormatException e) {
                    yield "Please enter a valid income amount.";
                }
            }
            case COLLECTING_EMPLOYMENT -> {
                data.setEmploymentType(input.trim());
                session.setState(ConversationState.CONFIRMING);
                yield confirmationSummary(data);
            }
            case CONFIRMING -> {
                if (input.trim().toLowerCase().startsWith("y")) {
                    yield submitToOrchestrator(session);
                } else {
                    session.setState(ConversationState.COLLECTING_NAME);
                    yield "Let's start over. What is your full name?";
                }
            }
            case SUBMITTED -> "Your application has been submitted and is being processed. You'll receive updates shortly.";
            case ERROR -> "Something went wrong. Please try again or contact support.";
        };
    }

    private String confirmationSummary(ConversationSession.LoanApplicationData data) {
        return String.format("""
                Please confirm your application details:
                - Name: %s
                - Amount: %s %,.2f
                - Tenure: %d months
                - Monthly Income: %,.2f
                - Employment: %s
                
                Type 'yes' to submit or 'no' to start over.""",
                data.getFullName(), data.getCurrency(), data.getRequestedAmount(),
                data.getTenureMonths(), data.getMonthlyIncome(), data.getEmploymentType());
    }

    private String submitToOrchestrator(ConversationSession session) {
        try {
            var data = session.getCollectedData();
            var body = Map.of(
                "applicantId", session.getSessionId(),
                "requestedAmount", data.getRequestedAmount(),
                "currency", data.getCurrency(),
                "tenureMonths", data.getTenureMonths()
            );

            orchestratorClient.post()
                    .uri("/api/v1/applications")
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();

            session.setState(ConversationState.SUBMITTED);
            return "Your loan application has been submitted successfully! We'll process it through our verification pipeline and notify you at each step.";
        } catch (Exception e) {
            session.setState(ConversationState.ERROR);
            return "Failed to submit application. Please try again later.";
        }
    }
}
