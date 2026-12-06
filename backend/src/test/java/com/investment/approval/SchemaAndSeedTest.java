package com.investment.approval;

import com.investment.approval.catalog.CategoryRepository;
import com.investment.approval.catalog.CostCenter;
import com.investment.approval.catalog.CostCenterRepository;
import com.investment.approval.security.Role;
import com.investment.approval.security.User;
import com.investment.approval.security.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies the Flyway migrations apply and the demo seed (users, roles, categories,
 * cost centers) is readable through the JPA layer.
 */
@Transactional
class SchemaAndSeedTest extends AbstractIntegrationTest {

    @Autowired
    private UserRepository users;

    @Autowired
    private CategoryRepository categories;

    @Autowired
    private CostCenterRepository costCenters;

    @Test
    void seedDataIsReadable() {
        assertEquals(7L, users.count());
        assertEquals(3L, categories.count());
        assertEquals(4L, costCenters.count());

        User alice = users.findByUsername("alice").orElseThrow();
        assertEquals(1, alice.getRoles().size());
        assertTrue(alice.getRoles().contains(Role.REQUESTER));

        User bob = users.findByUsername("bob").orElseThrow();
        assertTrue(bob.getRoles().contains(Role.APPROVER));

        User erin = users.findByUsername("erin").orElseThrow();
        assertTrue(erin.getRoles().contains(Role.REQUESTER));
        assertTrue(erin.getRoles().contains(Role.APPROVER));

        User frank = users.findByUsername("frank").orElseThrow();
        assertEquals(1, frank.getRoles().size());
        assertTrue(frank.getRoles().contains(Role.REQUESTER));

        User grace = users.findByUsername("grace").orElseThrow();
        assertEquals(1, grace.getRoles().size());
        assertTrue(grace.getRoles().contains(Role.REQUESTER));

        CostCenter engineering = costCenters.findAll().stream()
                .filter(c -> "Engineering".equals(c.getName()))
                .findFirst()
                .orElseThrow();
        assertEquals("IT Equipment", engineering.getCategory().getName());
    }
}
