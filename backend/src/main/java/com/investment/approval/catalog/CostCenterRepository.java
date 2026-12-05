package com.investment.approval.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CostCenterRepository extends JpaRepository<CostCenter, Long> {

    List<CostCenter> findByCategoryIdOrderByName(Long categoryId);
}
