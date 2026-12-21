package com.example.denta.repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.example.denta.model.Doctor;
import com.example.denta.model.Treatment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcCatalogRepository implements CatalogRepository {
    private static final RowMapper<Treatment> TREATMENT = (rs, row) ->
            new Treatment(rs.getInt("id"), rs.getString("name"), rs.getInt("fee"));
    private final JdbcTemplate jdbc;

    public JdbcCatalogRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Doctor> doctors() {
        Map<Integer, List<Treatment>> offers = new HashMap<>();
        jdbc.query("""
                SELECT dt.doctor_id, t.id, t.name, t.fee
                FROM doctor_treatments dt JOIN treatments t ON t.id = dt.treatment_id
                ORDER BY t.id
                """, rs -> {
            offers.computeIfAbsent(rs.getInt("doctor_id"), key -> new ArrayList<>())
                    .add(TREATMENT.mapRow(rs, 0));
        });
        return jdbc.query("SELECT * FROM doctors ORDER BY id", (rs, row) -> {
            int id = rs.getInt("id");
            return new Doctor(id, rs.getString("name"), rs.getString("specialty"),
                    rs.getInt("experience"), rs.getString("bio"), rs.getInt("first_hour"),
                    rs.getInt("last_hour"), offers.getOrDefault(id, List.of()));
        });
    }

    @Override
    public List<Treatment> treatments() {
        return jdbc.query("SELECT id, name, fee FROM treatments ORDER BY id", TREATMENT);
    }

    @Override
    public Optional<Treatment> lockTreatment(int id) {
        return jdbc.query("SELECT id, name, fee FROM treatments WHERE id = ? FOR UPDATE",
                TREATMENT, id).stream().findFirst();
    }

    @Override
    public List<Integer> lockDoctorIds() {
        return jdbc.queryForList("SELECT id FROM doctors ORDER BY id FOR UPDATE", Integer.class);
    }

    @Override
    public int create(String name, int fee, List<Integer> doctorIds) {
        int id = jdbc.queryForObject("""
                SELECT id FROM FINAL TABLE (INSERT INTO treatments (name, fee) VALUES (?, ?))
                """, Integer.class, name, fee);
        link(id, doctorIds);
        return id;
    }

    @Override
    public void update(int id, String name, int fee, List<Integer> doctorIds) {
        jdbc.update("UPDATE treatments SET name = ?, fee = ? WHERE id = ?", name, fee, id);
        jdbc.update("DELETE FROM doctor_treatments WHERE treatment_id = ?", id);
        link(id, doctorIds);
    }

    private void link(int id, List<Integer> doctorIds) {
        for (int doctorId : doctorIds) {
            jdbc.update("INSERT INTO doctor_treatments (doctor_id, treatment_id) VALUES (?, ?)",
                    doctorId, id);
        }
    }

    @Override
    public void delete(int id) {
        jdbc.update("DELETE FROM treatments WHERE id = ?", id);
    }
}
