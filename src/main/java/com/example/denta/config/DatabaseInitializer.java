package com.example.denta.config;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class DatabaseInitializer {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;

    public DatabaseInitializer(JdbcTemplate jdbc, TransactionTemplate transactions) {
        this.jdbc = jdbc;
        this.transactions = transactions;
    }

    @PostConstruct
    public void initialize() {
        runScript("schema.sql");
        int doctorCount = jdbc.queryForObject("SELECT COUNT(*) FROM doctors", Integer.class);
        if (doctorCount == 0) {
            transactions.executeWithoutResult(status -> runScript("data.sql"));
        }
    }

    private void runScript(String filename) {
        var script = new ResourceDatabasePopulator(new ClassPathResource(filename));
        script.setSqlScriptEncoding("UTF-8");
        script.execute(jdbc.getDataSource());
    }
}
