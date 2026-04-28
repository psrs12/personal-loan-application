package com.loanapp.pricing.model;

public record PricingResult(
    double interestRate,        // Annual percentage rate
    double monthlyEmi,
    double totalRepayment,
    double totalInterest,
    double processingFee,
    int tenureMonths,
    double approvedAmount,
    String offerValidUntil,     // ISO date
    String remarks
) {}
