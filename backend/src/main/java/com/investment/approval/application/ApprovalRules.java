package com.investment.approval.application;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Pure business rule: how many approvals an application needs for a given amount.
 * {@code ceil(amount / 1000)}, matching the requirement "one approver per started 1000".
 */
public final class ApprovalRules {

    private ApprovalRules() {
    }

    public static int requiredApprovals(BigDecimal amount) {
        return amount.divide(BigDecimal.valueOf(1000), 0, RoundingMode.CEILING).intValueExact();
    }
}
