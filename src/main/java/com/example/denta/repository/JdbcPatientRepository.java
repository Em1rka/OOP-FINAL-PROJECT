package com.example.denta.repository;

import java.util.Optional;

import com.example.denta.model.Patient;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcPatientRepository implements PatientRepository {
    private final JdbcTemplate jdbc;

    public JdbcPatientRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void create(String name, String phone, String passwordHash) {
        jdbc.update("INSERT INTO patients (name, phone, password_hash) VALUES (?, ?, ?)",
                name, phone, passwordHash);
    }

    @Override
    public Optional<Patient> findByPhone(String phone) {
        return jdbc.query("SELECT id, name, phone FROM patients WHERE phone = ?",
                (rs, row) -> new Patient(rs.getInt("id"), rs.getString("name"), rs.getString("phone")),
                phone).stream().findFirst();
    }

    @Override
    public Optional<String> passwordHash(String phone) {
        return jdbc.queryForList("SELECT password_hash FROM patients WHERE phone = ?", String.class, phone)
                .stream().findFirst();
    }
}
