package com.example.denta;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;

import com.example.denta.config.DatabaseInitializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.jdbc.datasource.init.ScriptStatementFailedException;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;

class FileDatabaseTest {
    @Test
    void repeatedStartupKeepsEditedAndDeletedSeedData(@TempDir Path directory) throws Exception {
        var properties = new Properties();
        try (var stream = new ClassPathResource("application.properties").getInputStream()) {
            properties.load(stream);
        }
        String url = properties.getProperty("spring.datasource.url");
        String options = url.substring(url.indexOf(';'));
        String fixture = "jdbc:h2:file:" + directory.resolve("test-db").toAbsolutePath() + options;
        try (var db = DriverManager.getConnection(fixture); var statement = db.createStatement()) {
            initialize(db);
            assertEquals(1, statement.executeUpdate("UPDATE treatments SET fee = 999 WHERE id = 1"));
            assertEquals(1, statement.executeUpdate("DELETE FROM treatments WHERE id = 6"));
        }
        try (var db = DriverManager.getConnection(fixture); var statement = db.createStatement()) {
            initialize(db);
            try (var result = statement.executeQuery("""
                    SELECT (SELECT COUNT(*) FROM doctors) AS roster,
                           (SELECT COUNT(*) FROM treatments) AS price_list,
                           (SELECT COUNT(*) FROM doctor_treatments) AS links,
                           (SELECT fee FROM treatments WHERE id = 1) AS fee
                    """)) {
                assertTrue(result.next());
                assertEquals(4, result.getInt("roster"));
                assertEquals(5, result.getInt("price_list"));
                assertEquals(9, result.getInt("links"));
                assertEquals(999, result.getInt("fee"));
            }
        }
    }

    @Test
    void failedSeedCanBeRetriedWithoutPartialData() throws Exception {
        try (var db = DriverManager.getConnection("jdbc:h2:mem:"); var statement = db.createStatement()) {
            initialize(db);
            statement.executeUpdate("DELETE FROM doctor_treatments");
            statement.executeUpdate("DELETE FROM doctors");

            assertThrows(ScriptStatementFailedException.class, () -> initialize(db));
            try (var result = statement.executeQuery("SELECT COUNT(*) FROM doctors")) {
                assertTrue(result.next());
                assertEquals(0, result.getInt(1));
            }

            statement.executeUpdate("DELETE FROM treatments");
            initialize(db);
            try (var result = statement.executeQuery("SELECT COUNT(*) FROM doctor_treatments")) {
                assertTrue(result.next());
                assertEquals(10, result.getInt(1));
            }
        }
    }

    private void initialize(Connection db) {
        var source = new SingleConnectionDataSource(db, true);
        var transactions = new TransactionTemplate(new JdbcTransactionManager(source));
        new DatabaseInitializer(new JdbcTemplate(source), transactions).initialize();
    }
}
