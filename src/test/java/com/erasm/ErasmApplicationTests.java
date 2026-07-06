package com.erasm;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Sanity check: the full Spring application context must start successfully -
 * all beans wire up, security config loads, JPA entities map cleanly, etc.
 */
@SpringBootTest
@ActiveProfiles("test")
class ErasmApplicationTests {

    @Test
    void contextLoads() {
        // If the application context fails to start, this test fails automatically.
    }
}
