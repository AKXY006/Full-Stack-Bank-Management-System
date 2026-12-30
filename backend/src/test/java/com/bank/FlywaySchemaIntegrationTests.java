package com.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.bank.repository.AppUserRepository;
import com.bank.repository.RefreshTokenRepository;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:flywaydb;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.bootstrap.seed-demo-data=false"
})
class FlywaySchemaIntegrationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Test
    void migrationCreatesASchemaThatMatchesTheEntities() {
        Integer tables = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_schema = 'public'",
                Integer.class
        );
        assertNotNull(tables);
        // Eight application tables plus Flyway's own schema history table.
        assertEquals(9, tables);

        assertTrue(userRepository.findByEmailIgnoreCase("admin@test.local").isPresent());
        assertEquals(0, refreshTokenRepository.count());
    }
}
