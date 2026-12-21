package com.example.denta.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.example.denta.model.Appointment;
import com.example.denta.model.AppointmentStatus;
import com.example.denta.model.Patient;
import com.example.denta.model.Reservation;
import com.example.denta.model.Treatment;
import com.example.denta.model.Visit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcAppointmentRepository implements AppointmentRepository {
    private static final String VISITS = """
            SELECT a.id, a.patient_id, p.name, p.phone, a.doctor_id, d.name AS doctor_name,
                   a.treatment_name, a.fee, a.starts_at, a.status
            FROM appointments a
            JOIN doctors d ON d.id = a.doctor_id
            JOIN patients p ON p.id = a.patient_id
            """;
    private static final RowMapper<Visit> VISIT = (rs, row) -> new Visit(
            rs.getInt("id"),
            new Patient(rs.getInt("patient_id"), rs.getString("name"), rs.getString("phone")),
            rs.getInt("doctor_id"), rs.getString("doctor_name"), rs.getString("treatment_name"),
            rs.getInt("fee"), rs.getObject("starts_at", LocalDateTime.class),
            AppointmentStatus.valueOf(rs.getString("status")));
    private final JdbcTemplate jdbc;

    public JdbcAppointmentRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Reservation> reservedOn(LocalDate date) {
        return jdbc.query("""
                SELECT doctor_id, patient_id, starts_at FROM appointments
                WHERE starts_at >= ? AND starts_at < ? AND status <> 'CANCELLED'
                """, (rs, row) -> new Reservation(rs.getInt("doctor_id"), rs.getInt("patient_id"),
                        rs.getObject("starts_at", LocalDateTime.class).toLocalTime()),
                date.atStartOfDay(), date.plusDays(1).atStartOfDay());
    }

    @Override
    public int create(int patientId, int doctorId, Treatment treatment, LocalDateTime start) {
        return jdbc.queryForObject("""
                SELECT id FROM FINAL TABLE (
                    INSERT INTO appointments (patient_id, doctor_id, treatment_id,
                                              treatment_name, fee, starts_at, status)
                    VALUES (?, ?, ?, ?, ?, ?, 'BOOKED')
                )
                """, Integer.class, patientId, doctorId, treatment.getId(), treatment.getName(), treatment.getFee(), start);
    }

    @Override
    public Optional<Appointment> find(int id) {
        return jdbc.query("SELECT id, patient_id, starts_at, status FROM appointments WHERE id = ?",
                (rs, row) -> new Appointment(rs.getInt("id"), rs.getInt("patient_id"),
                        rs.getObject("starts_at", LocalDateTime.class), AppointmentStatus.valueOf(rs.getString("status"))),
                id).stream().findFirst();
    }

    @Override
    public boolean saveStatus(Appointment appointment) {
        return jdbc.update("UPDATE appointments SET status = ? WHERE id = ? AND status = 'BOOKED'",
                appointment.getStatus().name(), appointment.getId()) == 1;
    }

    @Override
    public List<Visit> forPatient(int patientId) {
        return jdbc.query(VISITS + "WHERE a.patient_id = ? ORDER BY a.starts_at DESC, a.id DESC",
                VISIT, patientId);
    }

    @Override
    public List<Visit> forDate(LocalDate date) {
        return jdbc.query(VISITS + "WHERE a.starts_at >= ? AND a.starts_at < ? ORDER BY a.starts_at, a.id",
                VISIT, date.atStartOfDay(), date.plusDays(1).atStartOfDay());
    }
}
