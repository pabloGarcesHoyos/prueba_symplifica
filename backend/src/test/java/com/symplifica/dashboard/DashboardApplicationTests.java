package com.symplifica.dashboard;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Smoke test: verifies the full Spring context wires up correctly (datasource,
 * cache, RestClient, JAXB parser, etc.) against the H2-backed test profile,
 * with no dependency on a real PostgreSQL instance or network access.
 */
@SpringBootTest
class DashboardApplicationTests {

    @Test
    void contextLoads() {
    }
}
