package com.investment.approval.application;

import com.investment.approval.approval.ApprovalDecision;
import com.investment.approval.approval.ApprovalDecisionRepository;
import com.investment.approval.approval.Decision;
import com.investment.approval.catalog.CategoryRepository;
import com.investment.approval.catalog.CostCenter;
import com.investment.approval.catalog.CostCenterRepository;
import com.investment.approval.common.InvalidRequestException;
import com.investment.approval.common.NotFoundException;
import com.investment.approval.common.PageResponse;
import com.investment.approval.security.Role;
import com.investment.approval.security.User;
import com.investment.approval.security.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationService.class);

    private static final int MAX_PAGE_SIZE = 100;

    private final InvestmentApplicationRepository applications;
    private final ApprovalDecisionRepository decisions;
    private final CostCenterRepository costCenters;
    private final CategoryRepository categories;
    private final UserRepository users;

    public ApplicationService(InvestmentApplicationRepository applications,
                              ApprovalDecisionRepository decisions,
                              CostCenterRepository costCenters,
                              CategoryRepository categories,
                              UserRepository users) {
        this.applications = applications;
        this.decisions = decisions;
        this.costCenters = costCenters;
        this.categories = categories;
        this.users = users;
    }

    @Transactional
    public InvestmentApplicationResponse create(CreateApplicationRequest request, String username) {
        User requester = currentUser(username);

        if (!categories.existsById(request.categoryId())) {
            throw new InvalidRequestException("Category not found");
        }

        CostCenter costCenter = costCenters.findById(request.costCenterId())
                .orElseThrow(() -> new InvalidRequestException("Cost center not found"));

        if (!costCenter.getCategory().getId().equals(request.categoryId())) {
            throw new InvalidRequestException("Cost center does not belong to the selected category");
        }

        InvestmentApplication application = InvestmentApplication.create(
                request.title(),
                request.description(),
                request.amount(),
                request.currency(),
                requester,
                costCenter,
                ApprovalRules.requiredApprovals(request.amount()),
                referenceNumber());

        InvestmentApplication saved = applications.save(application);
        log.info("Investment application created: id={}, referenceNumber={}, requester={}, amount={}, currency={}, requiredApprovals={}",
                saved.getId(), saved.getReferenceNumber(), requester.getUsername(), saved.getAmount(),
                saved.getCurrency(), saved.getRequiredApprovals());
        return InvestmentApplicationResponse.from(saved);
    }

    private String referenceNumber() {
        long sequence = applications.nextReferenceNumber();
        return "IA-" + Year.now().getValue() + "-" + String.format("%04d", sequence);
    }

    @Transactional(readOnly = true)
    public PageResponse<InvestmentApplicationResponse> list(ApplicationStatus status, int page, int size,
                                                            String username) {
        User user = currentUser(username);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt", "id"));

        Specification<InvestmentApplication> spec = (root, query, cb) -> cb.conjunction();
        if (!user.getRoles().contains(Role.APPROVER)) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("requester").get("id"), user.getId()));
        }
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }

        Page<InvestmentApplication> result = applications.findAll(spec, pageable);
        List<Long> applicationIds = result.getContent().stream().map(InvestmentApplication::getId).toList();
        Map<Long, Integer> approvalCounts = approvalCounts(applicationIds);
        Set<Long> decidedIds = applicationIds.isEmpty()
                ? Set.of()
                : new HashSet<>(decisions.findApplicationIdsDecidedBy(user.getId(), applicationIds));

        List<InvestmentApplicationResponse> items = result.getContent().stream()
                .map(ia -> InvestmentApplicationResponse.from(
                        ia, approvalCounts.getOrDefault(ia.getId(), 0), List.of(),
                        decidedIds.contains(ia.getId())))
                .toList();

        return new PageResponse<>(items, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public InvestmentApplicationResponse get(Long id, String username) {
        User user = currentUser(username);
        InvestmentApplication application = applications.findById(id)
                .orElseThrow(() -> new NotFoundException("Investment application not found"));

        // Global access mode: approvers see everything, a requester sees only their own.
        if (!user.getRoles().contains(Role.APPROVER)
                && !application.getRequester().getId().equals(user.getId())) {
            throw new NotFoundException("Investment application not found");
        }

        return toResponse(application, user);
    }

    private InvestmentApplicationResponse toResponse(InvestmentApplication application, User user) {
        List<ApprovalDecision> decisionEntities = decisions.findByApplicationIdOrdered(application.getId());
        List<InvestmentApplicationResponse.DecisionResponse> decisionResponses = decisionEntities.stream()
                .map(InvestmentApplicationResponse.DecisionResponse::from)
                .toList();
        int receivedApprovals = (int) decisionEntities.stream()
                .filter(d -> d.getDecision() == Decision.APPROVE)
                .count();
        boolean userHasDecided = decisions.existsDecision(application.getId(), user.getId());
        return InvestmentApplicationResponse.from(application, receivedApprovals, decisionResponses, userHasDecided);
    }

    private Map<Long, Integer> approvalCounts(List<Long> applicationIds) {
        if (applicationIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Integer> counts = new HashMap<>();
        for (Object[] row : decisions.countByApplicationIdInAndDecision(applicationIds, Decision.APPROVE)) {
            counts.put((Long) row[0], ((Number) row[1]).intValue());
        }
        return counts;
    }

    private User currentUser(String username) {
        return users.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Current user not found"));
    }
}
