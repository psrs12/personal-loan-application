package com.loanapp.conversational.model;

import java.util.List;
import java.util.ArrayList;

public class ConversationSession {

    private String sessionId;
    private String channel; // WEB or MOBILE
    private ConversationState state;
    private LoanApplicationData collectedData;
    private List<ChatMessage> history;

    public ConversationSession() {
        this.state = ConversationState.GREETING;
        this.collectedData = new LoanApplicationData();
        this.history = new ArrayList<>();
    }

    public enum ConversationState {
        GREETING, COLLECTING_NAME, COLLECTING_AMOUNT, COLLECTING_CURRENCY,
        COLLECTING_TENURE, COLLECTING_INCOME, COLLECTING_EMPLOYMENT,
        CONFIRMING, SUBMITTED, ERROR
    }

    public record ChatMessage(String role, String content) {}

    public static class LoanApplicationData {
        private String fullName;
        private Double requestedAmount;
        private String currency;
        private Integer tenureMonths;
        private Double monthlyIncome;
        private String employmentType;

        public String getFullName() { return fullName; }
        public void setFullName(String v) { this.fullName = v; }
        public Double getRequestedAmount() { return requestedAmount; }
        public void setRequestedAmount(Double v) { this.requestedAmount = v; }
        public String getCurrency() { return currency; }
        public void setCurrency(String v) { this.currency = v; }
        public Integer getTenureMonths() { return tenureMonths; }
        public void setTenureMonths(Integer v) { this.tenureMonths = v; }
        public Double getMonthlyIncome() { return monthlyIncome; }
        public void setMonthlyIncome(Double v) { this.monthlyIncome = v; }
        public String getEmploymentType() { return employmentType; }
        public void setEmploymentType(String v) { this.employmentType = v; }
    }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String v) { this.sessionId = v; }
    public String getChannel() { return channel; }
    public void setChannel(String v) { this.channel = v; }
    public ConversationState getState() { return state; }
    public void setState(ConversationState v) { this.state = v; }
    public LoanApplicationData getCollectedData() { return collectedData; }
    public List<ChatMessage> getHistory() { return history; }
}
