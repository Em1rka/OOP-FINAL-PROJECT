package com.example.denta.model;

import java.util.Objects;

public class Treatment {
    private int id;
    private String name;
    private int fee;

    public Treatment() {}

    public Treatment(int id, String name, int fee) {
        this.id = id;
        this.name = name;
        this.fee = fee;
    }

    public int getId() {return id;}
    public void setId(int id) {this.id = id;}

    public String getName() {return name;}
    public void setName(String name) {this.name = name;}

    public int getFee() {return fee;}
    public void setFee(int fee) {this.fee = fee;}

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Treatment treatment)) {
            return false;
        }
        return id == treatment.id && fee == treatment.fee && Objects.equals(name, treatment.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, fee);
    }

    @Override
    public String toString() {
        return "Treatment[id=" + id + ", name=" + name + ", fee=" + fee + "]";
    }
}
