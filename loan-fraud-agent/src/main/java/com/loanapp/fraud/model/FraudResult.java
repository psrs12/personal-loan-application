package com.loanapp.fraud.model;

public record FraudResult(
    double fraudScore,          // 0.0 (clean) to 1.0 (fraud)
    boolean flagged,
    boolean deviceTrusted,
    boolean ipRiskClean,
    boolean velocityCheckPassed,
    String riskCategory,        // LOW, MEDIUM, HIGH, CRITICAL
    String remarks
) {}
