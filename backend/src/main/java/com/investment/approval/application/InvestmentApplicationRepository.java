package com.investment.approval.application;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InvestmentApplicationRepository
        extends JpaRepository<InvestmentApplication, Long>, JpaSpecificationExecutor<InvestmentApplication> {

    @Override
    @EntityGraph(attributePaths = {"requester", "costCenter", "costCenter.category"})
    Page<InvestmentApplication> findAll(Specification<InvestmentApplication> spec, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from InvestmentApplication a where a.id = :id")
    Optional<InvestmentApplication> findByIdForUpdate(@Param("id") Long id);

    @Query(value = "SELECT nextval('ia_reference_seq')", nativeQuery = true)
    Long nextReferenceNumber();
}
