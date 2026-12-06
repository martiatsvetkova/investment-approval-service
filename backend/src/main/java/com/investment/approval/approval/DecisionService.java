package com.investment.approval.approval;

import com.investment.approval.application.ApplicationStatus;
import com.investment.approval.application.InvestmentApplication;
import com.investment.approval.application.InvestmentApplicationRepository;
import com.investment.approval.application.InvestmentApplicationResponse;
import com.investment.approval.common.ConflictException;
import com.investment.approval.common.ForbiddenException;
import com.investment.approval.common.NotFoundException;
import com.investment.approval.notification.FinalizationEventPublisher;
import com.investment.approval.notification.InvestmentApplicationFinalizedEvent;
import com.investment.approval.security.User;
import com.investment.approval.security.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DecisionService {

    private final InvestmentApplicationRepository applications;
    private final ApprovalDecisionRepository decisions;
    private final UserRepository users;
    private final FinalizationEventPublisher eventPublisher;

    public DecisionService(InvestmentApplicationRepository applications,
                           ApprovalDecisionRepository decisions,
                           UserRepository users,
                           FinalizationEventPublisher eventPublisher) {
        this.applications = applications;
        this.decisions = decisions;
        this.users = users;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public InvestmentApplicationResponse decide(Long applicationId, DecisionRequest request, String username) {
        User approver = currentUser(username);

        // PESSIMISTIC_WRITE serializes concurrent decisions on the same application.
        InvestmentApplication application = applications.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new NotFoundException("Investment application not found"));

        if (application.getRequester().getId().equals(approver.getId())) {
            throw new ForbiddenException("Cannot approve or reject your own application");
        }
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new ConflictException("Application is already finalized");
        }
        if (decisions.existsDecision(applicationId, approver.getId())) {
            throw new ConflictException("Approver has already recorded a decision");
        }

        decisions.save(new ApprovalDecision(application, approver, request.decision(), request.comment()));

        if (request.decision() == Decision.REJECT) {
            application.finalizeStatus(ApplicationStatus.REJECTED);
            publishFinalized(application);
        } else if (decisions.countByApplicationIdAndDecision(applicationId, Decision.APPROVE)
                >= application.getRequiredApprovals()) {
            application.finalizeStatus(ApplicationStatus.APPROVED);
            publishFinalized(application);
        }

        return toResponse(application);
    }

    private void publishFinalized(InvestmentApplication application) {
        eventPublisher.publish(InvestmentApplicationFinalizedEvent.of(
                application.getId(), application.getRequester().getId(), application.getStatus()));
    }

    private InvestmentApplicationResponse toResponse(InvestmentApplication application) {
        List<ApprovalDecision> decisionEntities = decisions.findByApplicationIdOrdered(application.getId());
        List<InvestmentApplicationResponse.DecisionResponse> decisionResponses = decisionEntities.stream()
                .map(InvestmentApplicationResponse.DecisionResponse::from)
                .toList();
        int receivedApprovals = (int) decisionEntities.stream()
                .filter(d -> d.getDecision() == Decision.APPROVE)
                .count();
        // The current approver just recorded a decision, so they have decided.
        return InvestmentApplicationResponse.from(application, receivedApprovals, decisionResponses, true);
    }

    private User currentUser(String username) {
        return users.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Current user not found"));
    }
}
