package com.example.denta.model;

public class StatusChange {
    private AppointmentStatus status;

    public StatusChange() {}

    public StatusChange(AppointmentStatus status) {
        this.status = status;
    }

    public AppointmentStatus getStatus() {return status;}
    public void setStatus(AppointmentStatus status) {this.status = status;}
}
