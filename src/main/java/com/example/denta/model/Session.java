package com.example.denta.model;

public class Session {
    private String csrf;
    private String role;
    private Patient patient;

    public Session() {}

    public Session(String csrf, String role, Patient patient) {
        this.csrf = csrf;
        this.role = role;
        this.patient = patient;
    }

    public String getCsrf() {return csrf;}
    public void setCsrf(String csrf) {this.csrf = csrf;}

    public String getRole() {return role;}
    public void setRole(String role) {this.role = role;}

    public Patient getPatient() {return patient;}
    public void setPatient(Patient patient) {this.patient = patient;}
}
