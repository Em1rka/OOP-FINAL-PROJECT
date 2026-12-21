package com.example.denta.model;

import java.time.LocalDateTime;
import java.util.Objects;

public class Appointment {
    private final int id;
    private final int patientId;
    private final LocalDateTime startsAt;
    private AppointmentStatus status;

    public Appointment(int id, int patientId, LocalDateTime startsAt, AppointmentStatus status) {
        this.id = id;
        this.patientId = patientId;
        this.startsAt = Objects.requireNonNull(startsAt);
        this.status = Objects.requireNonNull(status);
    }

    public void cancel(LocalDateTime now, boolean byStaff) {
        requireBooked();
        if (!byStaff && !startsAt.isAfter(now)) {
            throw new IllegalStateException("Приём уже начался. Обратитесь в клинику.");
        }
        status = AppointmentStatus.CANCELLED;
    }

    public void complete(LocalDateTime now) {
        requireBooked();
        if (startsAt.isAfter(now)) {
            throw new IllegalStateException("Этот приём ещё не начался.");
        }
        status = AppointmentStatus.COMPLETED;
    }

    private void requireBooked() {
        if (status != AppointmentStatus.BOOKED) {
            throw new IllegalStateException("Статус этой записи уже изменился.");
        }
    }

    public int getId() {return id;}
    public int getPatientId() {return patientId;}
    public LocalDateTime getStartsAt() {return startsAt;}
    public AppointmentStatus getStatus() {return status;}

    @Override
    public boolean equals(Object other) {
        return other instanceof Appointment appointment && id == appointment.id;
    }

    @Override
    public int hashCode() {
        return id;
    }

    @Override
    public String toString() {
        return "Appointment[id=" + id + ", startsAt=" + startsAt + ", status=" + status + "]";
    }
}
