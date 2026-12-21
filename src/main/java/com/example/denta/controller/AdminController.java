package com.example.denta.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.example.denta.model.Offer;
import com.example.denta.model.StatusChange;
import com.example.denta.model.Treatment;
import com.example.denta.model.Visit;
import com.example.denta.service.AppointmentService;
import com.example.denta.service.CatalogService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AppointmentService appointments;
    private final CatalogService catalog;

    public AdminController(AppointmentService appointments, CatalogService catalog) {
        this.appointments = appointments;
        this.catalog = catalog;
    }

    @GetMapping("/appointments")
    public List<Visit> visits(@RequestParam LocalDate date) {
        return appointments.forDate(date);
    }

    @PatchMapping("/appointments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void change(@PathVariable int id, @RequestBody StatusChange change) {
        appointments.changeStatus(id, change.getStatus());
    }

    @GetMapping("/treatments")
    public List<Treatment> treatments() {
        return catalog.treatments();
    }

    @PostMapping("/treatments")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Integer> create(@RequestBody Offer offer) {
        return Map.of("id", catalog.create(offer));
    }

    @PutMapping("/treatments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable int id, @RequestBody Offer offer) {
        catalog.update(id, offer);
    }

    @DeleteMapping("/treatments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable int id) {
        catalog.delete(id);
    }
}
