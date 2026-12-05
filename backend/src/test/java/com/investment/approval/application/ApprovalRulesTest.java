package com.investment.approval.application;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApprovalRulesTest {

    @Test
    void computesRequiredApprovalsOnBoundaries() {
        assertEquals(1, ApprovalRules.requiredApprovals(new BigDecimal("0.01")));
        assertEquals(1, ApprovalRules.requiredApprovals(new BigDecimal("1")));
        assertEquals(1, ApprovalRules.requiredApprovals(new BigDecimal("1000")));
        assertEquals(2, ApprovalRules.requiredApprovals(new BigDecimal("1000.01")));
        assertEquals(2, ApprovalRules.requiredApprovals(new BigDecimal("2000")));
        assertEquals(3, ApprovalRules.requiredApprovals(new BigDecimal("2500")));
        assertEquals(3, ApprovalRules.requiredApprovals(new BigDecimal("3000")));
        assertEquals(4, ApprovalRules.requiredApprovals(new BigDecimal("3000.01")));
    }
}
