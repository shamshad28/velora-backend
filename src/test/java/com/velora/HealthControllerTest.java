package com.velora;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.velora.common.HealthController;
import org.junit.jupiter.api.Test;

class HealthControllerTest {

    @Test
    void healthReportsUp() {
        assertEquals("UP", new HealthController().health().get("status"));
    }
}
