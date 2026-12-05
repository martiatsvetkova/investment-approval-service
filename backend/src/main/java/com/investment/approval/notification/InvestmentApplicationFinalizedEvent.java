package com.investment.approval.notification;

import com.investment.approval.application.ApplicationStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event emitted when an investment application reaches a final status
 * (APPROVED or REJECTED). Carries plain values only, never a JPA entity.
 */
public record InvestmentApplicationFinalizedEvent(
        UUID eventId,
        String eventType,
        int eventVersion,
        Long applicationId,
        Long requesterId,
        ApplicationStatus status,
        Instant occurredAt) {

    public static InvestmentApplicationFinalizedEvent of(Long applicationId, Long requesterId,
                                                         ApplicationStatus status) {
        return new InvestmentApplicationFinalizedEvent(
                UUID.randomUUID(),
                "InvestmentApplicationFinalized",
                1,
                applicationId,
                requesterId,
                status,
                Instant.now());
    }
}
