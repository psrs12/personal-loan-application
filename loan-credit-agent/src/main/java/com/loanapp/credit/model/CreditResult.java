package com.loanapp.credit.model;

public record CreditResult(
    int creditScore,            // 300-850
    String bureau,              // Experian, Equifax, TransUnion
    int existingLoans,
    double totalOutstanding,
    double debtToIncomeRatio,
    boolean eligible,
    String grade,               // A, B, C, D, F
    String remarks
) {}
