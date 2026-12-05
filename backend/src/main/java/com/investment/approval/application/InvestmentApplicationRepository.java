package com.investment.approval.application;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface InvestmentApplicationRepository
        extends JpaRepository<InvestmentApplication, Long>, JpaSpecificationExecutor<InvestmentApplication> {

    @Override
    @EntityGraph(attributePaths = {"requester", "costCenter", "costCenter.category"})
    Page<InvestmentApplication> findAll(Specification<InvestmentApplication> spec, Pageable pageable);
}
