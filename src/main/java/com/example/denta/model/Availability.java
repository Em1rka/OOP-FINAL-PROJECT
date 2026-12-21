package com.example.denta.model;

import java.time.LocalTime;
import java.util.List;

public class Availability {
    private Doctor doctor;
    private List<LocalTime> slots;

    public Availability() {}

    public Availability(Doctor doctor, List<LocalTime> slots) {
        this.doctor = doctor;
        this.slots = slots;
    }

    public Doctor getDoctor() {return doctor;}
    public void setDoctor(Doctor doctor) {this.doctor = doctor;}

    public List<LocalTime> getSlots() {return slots;}
    public void setSlots(List<LocalTime> slots) {this.slots = slots;}
}
