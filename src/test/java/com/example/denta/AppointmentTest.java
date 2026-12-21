package com.example.denta;

import java.time.LocalDateTime;

import com.example.denta.model.Appointment;
import org.junit.jupiter.api.Test;

import static com.example.denta.model.AppointmentStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class AppointmentTest {
    private final LocalDateTime start = LocalDateTime.of(2026, 12, 10, 10, 0);
    private final Appointment visit = new Appointment(3, 5, start, BOOKED);

    @Test
    void patientCancellationClosesAtStartAndCompletionOpens() {
        assertThrows(IllegalStateException.class, () -> visit.complete(start.minusSeconds(1)));
        assertThrows(IllegalStateException.class, () -> visit.cancel(start, false));
        visit.complete(start);
        assertEquals(COMPLETED, visit.getStatus());
        assertThrows(IllegalStateException.class, () -> visit.cancel(start, true));
    }

    @Test
    void statusChangesDoNotChangeIdentity() {
        var copy = new Appointment(3, 5, start, BOOKED);
        visit.cancel(start.minusSeconds(1), false);
        assertEquals(copy, visit);
        assertEquals(copy.hashCode(), visit.hashCode());
        assertTrue(visit.toString().contains("CANCELLED"));
        assertThrows(IllegalStateException.class, () -> visit.complete(start));
    }
}
