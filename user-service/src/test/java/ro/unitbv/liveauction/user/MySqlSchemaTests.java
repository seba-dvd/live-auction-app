package ro.unitbv.liveauction.user;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Testcontainers;

import ro.unitbv.liveauction.user.dto.RegisterRequest;
import ro.unitbv.liveauction.user.service.AuthService;

/**
 * Starts the context against a real MySQL 8.4: runs the Flyway migrations and validates the JPA entities against them
 * ({@code ddl-auto=validate}). Skipped automatically when Docker is not available (CI always has Docker).
 * H2 in the "test" profile has no foreign keys or CHECK constraints from V1__init.sql, so the write paths that
 * depend on them are exercised here too.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class MySqlSchemaTests {

    @Autowired AuthService authService;
    @Autowired JdbcTemplate jdbc;

    @Test
    void migrationsMatchEntities() {
    }

    @Test
    void registerWritesAllRowsInForeignKeyOrder() {
        authService.register(new RegisterRequest("mysql.ana", "mysql.ana@example.com", "parola-sigura-123", "Ana"));

        assertThat(jdbc.queryForObject("select enabled from users where username = 'mysql.ana'", Integer.class))
                .isEqualTo(1);
        assertThat(jdbc.queryForList("select authority from authorities where username = 'mysql.ana'", String.class))
                .containsExactly("ROLE_USER");
        assertThat(jdbc.queryForObject("select balance from wallets where username = 'mysql.ana'", Long.class))
                .isEqualTo(1000L);
        assertThat(jdbc.queryForObject("""
                select t.type from wallet_transactions t join wallets w on w.id = t.wallet_id
                where w.username = 'mysql.ana'""", String.class)).isEqualTo("SIGNUP_BONUS");
    }
}
