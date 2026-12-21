package com.example.denta.model;

import java.time.LocalDateTime;

public class Booking {
    private int doctorId;
    private int treatmentId;
    private String treatmentName;
    private int fee;
    private LocalDateTime startsAt;

    public Booking() {}

    public Booking(int doctorId, int treatmentId, String treatmentName, int fee, LocalDateTime startsAt) {
        this.doctorId = doctorId;
        this.treatmentId = treatmentId;
        this.treatmentName = treatmentName;
        this.fee = fee;
        this.startsAt = startsAt;
    }

    public int getDoctorId() {return doctorId;}
    public void setDoctorId(int doctorId) {this.doctorId = doctorId;}

    public int getTreatmentId() {return treatmentId;}
    public void setTreatmentId(int treatmentId) {this.treatmentId = treatmentId;}

    public String getTreatmentName() {return treatmentName;}
    public void setTreatmentName(String treatmentName) {this.treatmentName = treatmentName;}

    public int getFee() {return fee;}
    public void setFee(int fee) {this.fee = fee;}

    public LocalDateTime getStartsAt() {return startsAt;}
    public void setStartsAt(LocalDateTime startsAt) {this.startsAt = startsAt;}
}
