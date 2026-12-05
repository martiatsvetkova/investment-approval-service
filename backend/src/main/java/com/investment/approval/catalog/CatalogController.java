package com.investment.approval.catalog;

import com.investment.approval.common.NotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final CategoryRepository categories;
    private final CostCenterRepository costCenters;

    public CatalogController(CategoryRepository categories, CostCenterRepository costCenters) {
        this.categories = categories;
        this.costCenters = costCenters;
    }

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return categories.findAll(Sort.by("name")).stream()
                .map(category -> new CategoryResponse(category.getId(), category.getName()))
                .toList();
    }

    @GetMapping("/categories/{id}/cost-centers")
    public List<CostCenterResponse> costCenters(@PathVariable Long id) {
        if (!categories.existsById(id)) {
            throw new NotFoundException("Category not found");
        }
        return costCenters.findByCategoryIdOrderByName(id).stream()
                .map(costCenter -> new CostCenterResponse(costCenter.getId(), costCenter.getName()))
                .toList();
    }
}
