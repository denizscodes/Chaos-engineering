package com.caraopt.dashboard;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class DashboardApiTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void testDashboardStatusEndpoint() {
        ResponseEntity<Map> res = restTemplate.getForEntity("/api/status", Map.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertTrue(res.getBody().containsKey("topology"));
        assertTrue(res.getBody().containsKey("chaos"));
        assertTrue(res.getBody().containsKey("load"));
    }

    @Test
    void testCaraOptEvaluateEndpoint() {
        ResponseEntity<Map> res = restTemplate.getForEntity("/api/cara-opt/evaluate", Map.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertTrue(res.getBody().containsKey("confidence_q"));
        assertTrue(res.getBody().containsKey("selected_action"));
    }

    @Test
    void testParetoEndpoint() {
        ResponseEntity<Map> res = restTemplate.getForEntity("/api/pareto", Map.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertTrue(res.getBody().containsKey("pareto_solutions"));
    }
}
