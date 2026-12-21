package com.example.denta.controller;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.example.denta.model.Booking;
import com.example.denta.model.Patient;
import com.example.denta.model.Registration;
import com.example.denta.model.Schedule;
import com.example.denta.model.Session;
import com.example.denta.model.Visit;
import com.example.denta.service.AppointmentService;
import com.example.denta.service.PatientService;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class PatientController {
    private final PatientService patients;
    private final AppointmentService appointments;

    public PatientController(PatientService patients, AppointmentService appointments) {
        this.patients = patients;
        this.appointments = appointments;
    }

    @GetMapping("/session")
    public Session session(Principal principal, CsrfToken csrf) {
        if (principal == null) {
            return new Session(csrf.getToken(), "GUEST", null);
        }
        Patient patient = currentPatient(principal);
        return new Session(csrf.getToken(), patient == null ? "ADMIN" : "PATIENT", patient);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public void register(@RequestBody Registration data) {
        patients.register(data.getName(), data.getPhone(), data.getPassword());
    }

    @GetMapping("/schedule")
    public Schedule schedule(@RequestParam(required = false) LocalDate date, Principal principal) {
        Patient patient = currentPatient(principal);
        return appointments.schedule(date, patient == null ? 0 : patient.getId());
    }

    @GetMapping("/appointments")
    public List<Visit> visits(Principal principal) {
        return appointments.forPatient(patients.patient(principal.getName()).getId());
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Integer> book(@RequestBody Booking booking, Principal principal) {
        int id = appointments.book(patients.patient(principal.getName()).getId(), booking);
        return Map.of("id", id);
    }

    @PostMapping("/appointments/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable int id, Principal principal) {
        appointments.cancelOwn(id, patients.patient(principal.getName()).getId());
    }

    private Patient currentPatient(Principal principal) {
        return principal == null || "admin".equals(principal.getName())
                ? null : patients.patient(principal.getName());
    }
}
