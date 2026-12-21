package com.example.denta.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import com.example.denta.model.Appointment;
import com.example.denta.model.AppointmentStatus;
import com.example.denta.model.Availability;
import com.example.denta.model.Booking;
import com.example.denta.model.Doctor;
import com.example.denta.model.Reservation;
import com.example.denta.model.Schedule;
import com.example.denta.model.Treatment;
import com.example.denta.model.Visit;
import com.example.denta.repository.AppointmentRepository;
import com.example.denta.repository.CatalogRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {
    private static final int HORIZON_DAYS = 30;
    private final AppointmentRepository visits;
    private final CatalogRepository catalog;
    private final Clock clock;

    public AppointmentService(AppointmentRepository visits, CatalogRepository catalog, Clock clock) {
        this.visits = visits;
        this.catalog = catalog;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Schedule schedule(LocalDate requested, int patientId) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();
        LocalDate date = requested == null ? today : requested;
        checkDate(date, today);
        List<Doctor> doctors = catalog.doctors();
        List<Availability> options = availability(doctors, date, now, patientId);

        if (requested == null && !hasFreeSlots(options)) {
            date = today.plusDays(1);
            options = availability(doctors, date, now, patientId);
        }
        return new Schedule(now, date, today.plusDays(HORIZON_DAYS), options);
    }

    private boolean hasFreeSlots(List<Availability> options) {
        for (Availability option : options) {
            if (!option.getSlots().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private List<Availability> availability(List<Doctor> doctors, LocalDate date,
                                             LocalDateTime now, int patientId) {
        List<Reservation> reserved = visits.reservedOn(date);
        List<Availability> options = new ArrayList<>();

        for (Doctor doctor : doctors) {
            List<LocalTime> slots = new ArrayList<>();
            for (LocalTime time : doctor.workingHours()) {
                if (date.atTime(time).isAfter(now) && !isReserved(reserved, doctor.getId(), patientId, time)) {
                    slots.add(time);
                }
            }
            options.add(new Availability(doctor, slots));
        }
        return options;
    }

    private boolean isReserved(List<Reservation> reserved, int doctorId, int patientId, LocalTime time) {
        for (Reservation visit : reserved) {
            if (visit.getTime().equals(time) && (visit.getDoctorId() == doctorId || visit.getPatientId() == patientId)) {
                return true;
            }
        }
        return false;
    }

    private Doctor getDoctorById(int id) {
        for (Doctor doctor : catalog.doctors()) {
            if (doctor.getId() == id) {
                return doctor;
            }
        }
        throw new NoSuchElementException("Врач не найден.");
    }

    @Transactional
    public int book(int patientId, Booking request) {
        if (request.getStartsAt() == null) {
            throw new IllegalArgumentException("Выберите дату и время.");
        }
        Treatment treatment = catalog.lockTreatment(request.getTreatmentId())
                .orElseThrow(() -> new NoSuchElementException("Услуга не найдена."));
        Doctor doctor = getDoctorById(request.getDoctorId());
        if (!doctor.getTreatments().contains(treatment)) {
            throw new IllegalArgumentException("Врач не оказывает эту услугу.");
        }
        if (request.getFee() != treatment.getFee() || !treatment.getName().equals(request.getTreatmentName())) {
            throw new IllegalStateException("Условия приёма изменились. Выберите услугу заново.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime start = request.getStartsAt();
        checkDate(start.toLocalDate(), now.toLocalDate());
        if (!start.isAfter(now) || !doctor.workingHours().contains(start.toLocalTime())) {
            throw new IllegalArgumentException("Выберите будущее время из расписания врача.");
        }
        try {
            return visits.create(patientId, doctor.getId(), treatment, start);
        } catch (DuplicateKeyException ex) {
            throw new IllegalStateException("Это время уже занято у вас или врача. Выберите другое.");
        }
    }

    private void checkDate(LocalDate date, LocalDate today) {
        if (date.isBefore(today) || date.isAfter(today.plusDays(HORIZON_DAYS))) {
            throw new IllegalArgumentException("Запись доступна с сегодняшнего дня на 30 дней вперёд.");
        }
    }

    public List<Visit> forPatient(int patientId) {
        return visits.forPatient(patientId);
    }

    public List<Visit> forDate(LocalDate date) {
        if (date.getYear() < 1900 || date.getYear() > 9999) {
            throw new IllegalArgumentException("Проверьте дату.");
        }
        return visits.forDate(date);
    }

    @Transactional
    public void cancelOwn(int id, int patientId) {
        Appointment visit = visits.find(id).filter(a -> a.getPatientId() == patientId)
                .orElseThrow(this::missing);
        visit.cancel(LocalDateTime.now(clock), false);
        save(visit);
    }

    @Transactional
    public void changeStatus(int id, AppointmentStatus target) {
        Appointment visit = visits.find(id).orElseThrow(this::missing);
        if (target == AppointmentStatus.COMPLETED) {
            visit.complete(LocalDateTime.now(clock));
        } else if (target == AppointmentStatus.CANCELLED) {
            visit.cancel(LocalDateTime.now(clock), true);
        } else {
            throw new IllegalArgumentException("Выберите завершение или отмену приёма.");
        }
        save(visit);
    }

    private void save(Appointment visit) {
        if (!visits.saveStatus(visit)) {
            throw new IllegalStateException("Статус этой записи уже изменился.");
        }
    }

    private NoSuchElementException missing() {
        return new NoSuchElementException("Запись не найдена.");
    }
}
