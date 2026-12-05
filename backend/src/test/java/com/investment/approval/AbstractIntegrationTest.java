package com.investment.approval;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Base class for full-context integration tests. Boots the application once with a shared
 * PostgreSQL container (see {@link TestcontainersConfiguration}) instead of starting a new
 * database per test class.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
public abstract class AbstractIntegrationTest {
}
