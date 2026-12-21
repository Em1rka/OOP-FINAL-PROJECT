package com.example.denta.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class Schedule {
    private LocalDateTime now;
    private LocalDate date;
    private LocalDate lastDate;
    private List<Availability> doctors;

    public Schedule() {}

    public Schedule(LocalDateTime now, LocalDate date, LocalDate lastDate, List<Availability> doctors) {
        this.now = now;
        this.date = date;
        this.lastDate = lastDate;
        this.doctors = doctors;
    }

    public LocalDateTime getNow() {return now;}
    public void setNow(LocalDateTime now) {this.now = now;}

    public LocalDate getDate() {return date;}
    public void setDate(LocalDate date) {this.date = date;}

    public LocalDate getLastDate() {return lastDate;}
    public void setLastDate(LocalDate lastDate) {this.lastDate = lastDate;}

    public List<Availability> getDoctors() {return doctors;}
    public void setDoctors(List<Availability> doctors) {this.doctors = doctors;}
}
