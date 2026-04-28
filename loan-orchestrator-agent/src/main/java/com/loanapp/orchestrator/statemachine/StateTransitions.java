package com.loanapp.orchestrator.statemachine;

import com.loanapp.orchestrator.model.ApplicationState;
import java.util.Map;
import java.util.Set;

import static com.loanapp.orchestrator.model.ApplicationState.*;

/**
 * Defines valid state transitions for the loan application workflow.
 */
public final class StateTransitions {

    private StateTransitions() {}

    private static final Map<ApplicationState, Set<ApplicationState>> TRANSITIONS = Map.ofEntries(
        Map.entry(INITIATED,               Set.of(KYC_PENDING, ERROR)),
        Map.entry(KYC_PENDING,             Set.of(KYC_COMPLETED, REJECTED, ERROR)),
        Map.entry(KYC_COMPLETED,           Set.of(DOCUMENT_PENDING, ERROR)),
        Map.entry(DOCUMENT_PENDING,        Set.of(DOCUMENT_COMPLETED, ERROR)),
        Map.entry(DOCUMENT_COMPLETED,      Set.of(FRAUD_CHECK_PENDING, ERROR)),
        Map.entry(FRAUD_CHECK_PENDING,     Set.of(FRAUD_CHECK_COMPLETED, REJECTED, ERROR)),
        Map.entry(FRAUD_CHECK_COMPLETED,   Set.of(CREDIT_CHECK_PENDING, ERROR)),
        Map.entry(CREDIT_CHECK_PENDING,    Set.of(CREDIT_CHECK_COMPLETED, REJECTED, ERROR)),
        Map.entry(CREDIT_CHECK_COMPLETED,  Set.of(UNDERWRITING_PENDING, ERROR)),
        Map.entry(UNDERWRITING_PENDING,    Set.of(UNDERWRITING_COMPLETED, REJECTED, ERROR)),
        Map.entry(UNDERWRITING_COMPLETED,  Set.of(PRICING_PENDING, ERROR)),
        Map.entry(PRICING_PENDING,         Set.of(OFFER_GENERATED, ERROR)),
        Map.entry(OFFER_GENERATED,         Set.of(OFFER_ACCEPTED, OFFER_REJECTED)),
        Map.entry(OFFER_ACCEPTED,          Set.of(DISBURSEMENT_PENDING, ERROR)),
        Map.entry(DISBURSEMENT_PENDING,    Set.of(COMPLETED, ERROR))
    );

    public static boolean isValid(ApplicationState from, ApplicationState to) {
        Set<ApplicationState> allowed = TRANSITIONS.get(from);
        return allowed != null && allowed.contains(to);
    }

    public static ApplicationState nextPendingState(ApplicationState current) {
        return switch (current) {
            case INITIATED -> KYC_PENDING;
            case KYC_COMPLETED -> DOCUMENT_PENDING;
            case DOCUMENT_COMPLETED -> FRAUD_CHECK_PENDING;
            case FRAUD_CHECK_COMPLETED -> CREDIT_CHECK_PENDING;
            case CREDIT_CHECK_COMPLETED -> UNDERWRITING_PENDING;
            case UNDERWRITING_COMPLETED -> PRICING_PENDING;
            case OFFER_ACCEPTED -> DISBURSEMENT_PENDING;
            default -> null;
        };
    }

    public static String agentForState(ApplicationState state) {
        return switch (state) {
            case KYC_PENDING -> "kyc";
            case DOCUMENT_PENDING -> "document";
            case FRAUD_CHECK_PENDING -> "fraud";
            case CREDIT_CHECK_PENDING -> "credit";
            case UNDERWRITING_PENDING -> "underwriting";
            case PRICING_PENDING -> "pricing";
            default -> null;
        };
    }
}
