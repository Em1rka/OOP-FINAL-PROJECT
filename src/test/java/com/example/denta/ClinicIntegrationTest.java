package com.example.denta;

import java.time.*;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.example.denta.model.Booking;
import com.example.denta.model.Offer;
import com.example.denta.service.AppointmentService;
import com.example.denta.service.CatalogService;
import com.example.denta.service.PatientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

import static com.example.denta.model.AppointmentStatus.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:clinic;DB_CLOSE_DELAY=-1",
        "clinic.admin-password=unused-test-fixture"
})
class ClinicIntegrationTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);
    private static final LocalDateTime SLOT = TODAY.atTime(11, 0);
    private static final String CONSULT = "Первичная консультация";
    @Autowired AppointmentService visits;
    @Autowired CatalogService catalog;
    @Autowired PatientService patients;
    @Autowired JdbcTemplate jdbc;
    private int first;
    private int second;

    @TestConfiguration
    static class FixedTime {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-12-10T04:00:00Z"), ZoneId.of("Asia/Bishkek"));
        }
    }

    @BeforeEach
    void reset() {
        jdbc.update("DELETE FROM appointments");
        jdbc.update("DELETE FROM patients");
        jdbc.update("DELETE FROM treatments WHERE id >= 100");
        jdbc.update("INSERT INTO patients(name, phone, password_hash) VALUES ('One', '+996000000001', 'unused'), "
                + "('Two', '+996000000002', 'unused')");
        first = patients.patient("+996000000001").getId();
        second = patients.patient("+996000000002").getId();
    }

    private Booking consult(int doctor, LocalDateTime time) {
        return new Booking(doctor, 1, CONSULT, 700, time);
    }

    @Test
    void onlyAvailableWorkingHoursAndValidOfferMayBeBooked() {
        var schedule = visits.schedule(null, first);
        assertEquals(TODAY, schedule.getDate());
        assertEquals(4, schedule.getDoctors().size());
        assertEquals(LocalTime.of(11, 0), schedule.getDoctors().getFirst().getSlots().getFirst());
        for (var invalid : List.of(SLOT.minusHours(1), SLOT.plusMinutes(1), SLOT.plusHours(2),
                SLOT.plusHours(7), SLOT.plusDays(31), SLOT.minusDays(1))) {
            assertThrows(IllegalArgumentException.class, () -> visits.book(first, consult(1, invalid)));
        }
        assertThrows(IllegalArgumentException.class, () -> visits.book(first, new Booking(1, 6, "Удаление зуба", 3000, SLOT)));
        assertThrows(IllegalStateException.class, () -> visits.book(first, new Booking(1, 1, CONSULT, 1, SLOT)));
        assertThrows(NoSuchElementException.class, () -> visits.book(first, consult(999, SLOT)));
        assertDoesNotThrow(() -> visits.book(first, consult(1, SLOT.plusDays(30))));
    }

    @Test
    void cancellationChecksOwnershipAndReleasesBothUniqueKeys() {
        int id = visits.book(first, consult(1, SLOT));
        assertTrue(visits.schedule(TODAY, first).getDoctors().stream()
                .noneMatch(d -> d.getSlots().contains(SLOT.toLocalTime())));
        assertThrows(NoSuchElementException.class, () -> visits.cancelOwn(id, second));
        assertThrows(IllegalStateException.class, () -> visits.book(first, consult(2, SLOT)));
        assertThrows(IllegalStateException.class, () -> visits.book(second, consult(1, SLOT)));
        assertThrows(IllegalStateException.class, () -> visits.changeStatus(id, COMPLETED));
        visits.cancelOwn(id, first);
        assertEquals(CANCELLED, visits.forPatient(first).getFirst().getStatus());
        visits.book(first, consult(2, SLOT));
        visits.book(second, consult(1, SLOT));
        assertEquals(3, visits.forDate(TODAY).size());
        assertEquals(1, visits.forPatient(second).size());
    }

    @Test
    void racingBookingsWithDifferentTreatmentLocksCannotDoubleBook() throws Exception {
        var gate = new CountDownLatch(1);
        var different = new Booking(1, 2, "Лечение кариеса", 2800, SLOT);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var one = executor.submit(() -> attempt(gate, first, consult(1, SLOT)));
            var two = executor.submit(() -> attempt(gate, second, different));
            gate.countDown();
            assertNotEquals(one.get(10, TimeUnit.SECONDS), two.get(10, TimeUnit.SECONDS));
        }
        assertEquals(1, visits.forDate(TODAY).size());
    }

    private boolean attempt(CountDownLatch gate, int patientId, Booking request) throws InterruptedException {
        gate.await();
        try {
            visits.book(patientId, request);
            return true;
        } catch (IllegalStateException ex) {
            assertEquals("Это время уже занято у вас или врача. Выберите другое.", ex.getMessage());
            return false;
        }
    }

    @Test
    void catalogCrudPreservesHistoryAndRollsBackInvalidEdits() {
        var offer = new Offer("Пробная услуга", 800, List.of(1, 2));
        int id = catalog.create(offer);
        var old = new Booking(1, id, offer.getName(), offer.getFee(), SLOT);
        visits.book(first, old);
        catalog.update(id, new Offer("Изменённая услуга", 950, List.of(1)));
        assertEquals(800, visits.forPatient(first).getFirst().getFee());
        assertEquals(offer.getName(), visits.forPatient(first).getFirst().getTreatmentName());
        assertThrows(IllegalStateException.class, () -> visits.book(second, old));
        assertThrows(IllegalStateException.class, () -> catalog.delete(id));
        assertThrows(IllegalArgumentException.class, () -> catalog.create(new Offer("Ошибка", 1, List.of(90))));
        int removable = catalog.create(offer);
        catalog.delete(removable);
        assertTrue(catalog.treatments().stream().noneMatch(t -> t.getId() == removable));
        assertThrows(NoSuchElementException.class, () -> catalog.delete(removable));
    }

    @Test
    void removingLastOfferRollsBackDoctorLinks() {
        try {
            catalog.delete(6);
            assertThrows(IllegalStateException.class, () -> catalog.delete(1));
            assertDoesNotThrow(() -> visits.book(first, consult(4, SLOT)));
        } finally {
            jdbc.update("INSERT INTO treatments (id, name, fee) VALUES (6, 'Удаление зуба', 3000)");
            jdbc.update("INSERT INTO doctor_treatments VALUES (4, 6)");
        }
    }

    @Test
    void staffCanCompleteStartedVisitOnlyOnce() {
        int id = visits.book(first, consult(1, SLOT));
        jdbc.update("UPDATE appointments SET starts_at = ? WHERE id = ?", SLOT.minusHours(1), id);
        visits.changeStatus(id, COMPLETED);
        assertEquals(COMPLETED, visits.forPatient(first).getFirst().getStatus());
        assertThrows(IllegalStateException.class, () -> visits.changeStatus(id, CANCELLED));
    }
}
