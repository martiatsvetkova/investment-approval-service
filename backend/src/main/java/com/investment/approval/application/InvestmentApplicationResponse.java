package com.investment.approval.application;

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

    public static InvestmentApplicationResponse from(InvestmentApplication application) {
        CostCenter costCenter = application.getCostCenter();
        Category category = costCenter.getCategory();
        User requester = application.getRequester();
        return new InvestmentApplicationResponse(
                application.getId(),
                application.getTitle(),
                application.getDescription(),
                application.getAmount(),
                application.getCurrency(),
                category.getId(),
                category.getName(),
                costCenter.getId(),
                costCenter.getName(),
                requester.getId(),
                requester.getUsername(),
                application.getStatus(),
                application.getRequiredApprovals(),
                0, // decisions are introduced in a later stage
                application.getCreatedAt(),
                application.getUpdatedAt(),
                application.getFinalizedAt(),
                List.of());
    }

    public record DecisionResponse(
            Long id,
            Long approverId,
            String approverUsername,
            Decision decision,
            String comment,
            Instant createdAt) {
    }
}
