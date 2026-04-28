package com.loanapp.kyc.model;

public record KycResult(
    boolean verified,
    boolean identityMatch,
    boolean addressVerified,
    boolean pepCheck,       // Politically Exposed Person
    boolean sanctionsCheck,
    String riskLevel,       // LOW, MEDIUM, HIGH
    String remarks
) {}
