package com.example.denta.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.example.denta.model.Appointment;
import com.example.denta.model.Reservation;
import com.example.denta.model.Treatment;
import com.example.denta.model.Visit;

public interface AppointmentRepository {
    List<Reservation> reservedOn(LocalDate date);
    int create(int patientId, int doctorId, Treatment treatment, LocalDateTime start);
    Optional<Appointment> find(int id);
    boolean saveStatus(Appointment appointment);
    List<Visit> forPatient(int patientId);
    List<Visit> forDate(LocalDate date);
}
