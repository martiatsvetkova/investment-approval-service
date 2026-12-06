package com.investment.approval.approval;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ApprovalDecisionRepository extends JpaRepository<ApprovalDecision, Long> {

    @EntityGraph(attributePaths = "approver")
    @Query("select d from ApprovalDecision d where d.application.id = :applicationId order by d.createdAt asc, d.id asc")
    List<ApprovalDecision> findByApplicationIdOrdered(@Param("applicationId") Long applicationId);

    @Query("select count(d) from ApprovalDecision d where d.application.id = :applicationId and d.decision = :decision")
    long countByApplicationIdAndDecision(@Param("applicationId") Long applicationId, @Param("decision") Decision decision);

    @Query("select count(d) > 0 from ApprovalDecision d where d.application.id = :applicationId and d.approver.id = :approverId")
    boolean existsDecision(@Param("applicationId") Long applicationId, @Param("approverId") Long approverId);

    @Query("""
            select d.application.id, count(d)
            from ApprovalDecision d
            where d.application.id in :applicationIds and d.decision = :decision
            group by d.application.id
            """)
    List<Object[]> countByApplicationIdInAndDecision(@Param("applicationIds") List<Long> applicationIds,
                                                     @Param("decision") Decision decision);

    @Query("""
            select d.application.id
            from ApprovalDecision d
            where d.approver.id = :approverId and d.application.id in :applicationIds
            """)
    List<Long> findApplicationIdsDecidedBy(@Param("approverId") Long approverId,
                                           @Param("applicationIds") List<Long> applicationIds);
}
