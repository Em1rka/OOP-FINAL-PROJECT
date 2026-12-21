package com.example.denta.model;

import java.time.LocalDateTime;

public class Visit {
    private int id;
    private Patient patient;
    private int doctorId;
    private String doctorName;
    private String treatmentName;
    private int fee;
    private LocalDateTime startsAt;
    private AppointmentStatus status;

    public Visit() {}

    public Visit(int id, Patient patient, int doctorId, String doctorName, String treatmentName, int fee,
                 LocalDateTime startsAt, AppointmentStatus status) {
        this.id = id;
        this.patient = patient;
        this.doctorId = doctorId;
        this.doctorName = doctorName;
        this.treatmentName = treatmentName;
        this.fee = fee;
        this.startsAt = startsAt;
        this.status = status;
    }

    public int getId() {return id;}
    public void setId(int id) {this.id = id;}

    public Patient getPatient() {return patient;}
    public void setPatient(Patient patient) {this.patient = patient;}

    public int getDoctorId() {return doctorId;}
    public void setDoctorId(int doctorId) {this.doctorId = doctorId;}

    public String getDoctorName() {return doctorName;}
    public void setDoctorName(String doctorName) {this.doctorName = doctorName;}

    public String getTreatmentName() {return treatmentName;}
    public void setTreatmentName(String treatmentName) {this.treatmentName = treatmentName;}

    public int getFee() {return fee;}
    public void setFee(int fee) {this.fee = fee;}

    public LocalDateTime getStartsAt() {return startsAt;}
    public void setStartsAt(LocalDateTime startsAt) {this.startsAt = startsAt;}

    public AppointmentStatus getStatus() {return status;}
    public void setStatus(AppointmentStatus status) {this.status = status;}
}
