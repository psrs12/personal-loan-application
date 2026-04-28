package com.loanapp.orchestrator.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "loan_applications")
public class LoanApplication {

    @Id
    private String id;

    @Column(nullable = false)
    private String applicantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationState state;

    private Double requestedAmount;
    private String currency;
    private Integer tenureMonths;

    // Agent results stored as JSON
    @Column(columnDefinition = "TEXT")
    private String kycResult;

    @Column(columnDefinition = "TEXT")
    private String fraudResult;

    @Column(columnDefinition = "TEXT")
    private String creditResult;

    @Column(columnDefinition = "TEXT")
    private String underwritingResult;

    @Column(columnDefinition = "TEXT")
    private String pricingResult;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    private String errorReason;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID().toString();
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = Instant.now();
    }

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getApplicantId() { return applicantId; }
    public void setApplicantId(String applicantId) { this.applicantId = applicantId; }
    public ApplicationState getState() { return state; }
    public void setState(ApplicationState state) { this.state = state; }
    public Double getRequestedAmount() { return requestedAmount; }
    public void setRequestedAmount(Double requestedAmount) { this.requestedAmount = requestedAmount; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Integer getTenureMonths() { return tenureMonths; }
    public void setTenureMonths(Integer tenureMonths) { this.tenureMonths = tenureMonths; }
    public String getKycResult() { return kycResult; }
    public void setKycResult(String kycResult) { this.kycResult = kycResult; }
    public String getFraudResult() { return fraudResult; }
    public void setFraudResult(String fraudResult) { this.fraudResult = fraudResult; }
    public String getCreditResult() { return creditResult; }
    public void setCreditResult(String creditResult) { this.creditResult = creditResult; }
    public String getUnderwritingResult() { return underwritingResult; }
    public void setUnderwritingResult(String underwritingResult) { this.underwritingResult = underwritingResult; }
    public String getPricingResult() { return pricingResult; }
    public void setPricingResult(String pricingResult) { this.pricingResult = pricingResult; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getErrorReason() { return errorReason; }
    public void setErrorReason(String errorReason) { this.errorReason = errorReason; }
}
