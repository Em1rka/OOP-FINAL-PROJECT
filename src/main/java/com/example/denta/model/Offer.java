package com.example.denta.model;

import java.util.List;

public class Offer {
    private String name;
    private int fee;
    private List<Integer> doctorIds;

    public Offer() {}

    public Offer(String name, int fee, List<Integer> doctorIds) {
        this.name = name;
        this.fee = fee;
        this.doctorIds = doctorIds;
    }

    public String getName() {return name;}
    public void setName(String name) {this.name = name;}

    public int getFee() {return fee;}
    public void setFee(int fee) {this.fee = fee;}

    public List<Integer> getDoctorIds() {return doctorIds;}
    public void setDoctorIds(List<Integer> doctorIds) {this.doctorIds = doctorIds;}
}
