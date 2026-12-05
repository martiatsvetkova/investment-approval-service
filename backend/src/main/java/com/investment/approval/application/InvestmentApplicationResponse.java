package com.investment.approval.application;

import com.investment.approval.approval.ApprovalDecision;
import com.investment.approval.approval.Decision;
import com.investment.approval.catalog.Category;
import com.investment.approval.catalog.CostCenter;
import com.investment.approval.security.User;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record InvestmentApplicationResponse(
        Long id,
        String title,
        String description,
        BigDecimal amount,
        String currency,
        Long categoryId,
        String categoryName,
        Long costCenterId,
        String costCenterName,
        Long requesterId,
        String requesterUsername,
        ApplicationStatus status,
        int requiredApprovals,
        int receivedApprovals,
        Instant createdAt,
        Instant updatedAt,
        Instant finalizedAt,
        List<DecisionResponse> decisions) {

    public static InvestmentApplicationResponse from(InvestmentApplication ia) {
        return from(ia, 0, List.of());
    }

    public static InvestmentApplicationResponse from(InvestmentApplication ia, int receivedApprovals,
                                                     List<DecisionResponse> decisions) {
        CostCenter costCenter = ia.getCostCenter();
        Category category = costCenter.getCategory();
        User requester = ia.getRequester();
        return new InvestmentApplicationResponse(
                ia.getId(),
                ia.getTitle(),
                ia.getDescription(),
                ia.getAmount(),
                ia.getCurrency(),
                category.getId(),
                category.getName(),
                costCenter.getId(),
                costCenter.getName(),
                requester.getId(),
                requester.getUsername(),
                ia.getStatus(),
                ia.getRequiredApprovals(),
                receivedApprovals,
                ia.getCreatedAt(),
                ia.getUpdatedAt(),
                ia.getFinalizedAt(),
                decisions);
    }

    public record DecisionResponse(
            Long id,
            Long approverId,
            String approverUsername,
            Decision decision,
            String comment,
            Instant createdAt) {

        public static DecisionResponse from(ApprovalDecision decision) {
            User approver = decision.getApprover();
            return new DecisionResponse(
                    decision.getId(),
                    approver.getId(),
                    approver.getUsername(),
                    decision.getDecision(),
                    decision.getComment(),
                    decision.getCreatedAt());
        }
    }
}
