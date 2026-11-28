package com.repairsystem.api.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Map;
import org.junit.jupiter.api.Test;

class HealthControllerTest {

    @Test
    void healthRespondeOk() {
        Map<String, Object> body = new HealthController().health();

        assertEquals("ok", body.get("status"));
        assertEquals("repairsystem-api", body.get("service"));
        assertNotNull(body.get("timestamp"));
    }
}
