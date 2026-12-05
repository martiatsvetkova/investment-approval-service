package com.investment.approval.application;

import com.investment.approval.catalog.CostCenter;
import com.investment.approval.security.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.investment.approval.common.InvalidRequestException;
import com.investment.approval.common.NotFoundException;
import com.investment.approval.common.PageResponse;
import com.investment.approval.catalog.CostCenterRepository;
import com.investment.approval.security.Role;
import com.investment.approval.security.UserRepository;

import java.util.List;

@Service
public class ApplicationService {

    private static final int MAX_PAGE_SIZE = 100;

    private final InvestmentApplicationRepository applications;
    private final CostCenterRepository costCenters;
    private final UserRepository users;

    public ApplicationService(InvestmentApplicationRepository applications,
                              CostCenterRepository costCenters,
                              UserRepository users) {
        this.applications = applications;
        this.costCenters = costCenters;
        this.users = users;
    }

    @Transactional
    public InvestmentApplicationResponse create(CreateApplicationRequest request, String username) {
        User requester = currentUser(username);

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
                ApprovalRules.requiredApprovals(request.amount()));

        return InvestmentApplicationResponse.from(applications.save(application));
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
        List<InvestmentApplicationResponse> items = result.getContent().stream()
                .map(InvestmentApplicationResponse::from)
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

        return InvestmentApplicationResponse.from(application);
    }

    private User currentUser(String username) {
        return users.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Current user not found"));
    }
}
