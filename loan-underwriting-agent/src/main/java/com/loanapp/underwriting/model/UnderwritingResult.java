package com.loanapp.underwriting.model;

public record UnderwritingResult(
    String decision,            // APPROVED, REJECTED, MANUAL_REVIEW
    double approvedAmount,
    double maxEligibleAmount,
    String riskTier,            // PRIME, NEAR_PRIME, SUBPRIME
    double debtServiceRatio,
    String conditions,          // Any conditions for approval
    String remarks
) {}
