
package com.ittracker.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class DatabaseHealthController {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseHealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/database")
    public Map<String, Object> checkDatabase() {

        Map<String, Object> result = jdbcTemplate.queryForMap("""
            SELECT
                USER AS DATABASE_USER,
                SYS_CONTEXT('USERENV', 'CON_NAME') AS CONTAINER_NAME
            FROM DUAL
            """);

        return Map.of(
            "success", true,
            "message", "Koneksi Oracle berhasil.",
            "database", result
        );
    }
}
