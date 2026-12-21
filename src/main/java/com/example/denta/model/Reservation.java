package com.example.denta.model;

import java.time.LocalTime;

public class Reservation {
    private int doctorId;
    private int patientId;
    private LocalTime time;

    public Reservation() {}

    public Reservation(int doctorId, int patientId, LocalTime time) {
        this.doctorId = doctorId;
        this.patientId = patientId;
        this.time = time;
    }

    public int getDoctorId() {return doctorId;}
    public void setDoctorId(int doctorId) {this.doctorId = doctorId;}

    public int getPatientId() {return patientId;}
    public void setPatientId(int patientId) {this.patientId = patientId;}

    public LocalTime getTime() {return time;}
    public void setTime(LocalTime time) {this.time = time;}
}
