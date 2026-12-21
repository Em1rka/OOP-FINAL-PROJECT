package com.example.denta.model;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class Doctor {
    private int id;
    private String name;
    private String specialty;
    private int experience;
    private String bio;
    private int firstHour;
    private int lastHour;
    private List<Treatment> treatments = List.of();

    public Doctor() {}

    public Doctor(int id, String name, String specialty, int experience, String bio, int firstHour,
                  int lastHour, List<Treatment> treatments) {
        this.id = id;
        this.name = name;
        this.specialty = specialty;
        this.experience = experience;
        this.bio = bio;
        this.firstHour = firstHour;
        this.lastHour = lastHour;
        this.treatments = List.copyOf(treatments);
    }

    public int getId() {return id;}
    public void setId(int id) {this.id = id;}

    public String getName() {return name;}
    public void setName(String name) {this.name = name;}

    public String getSpecialty() {return specialty;}
    public void setSpecialty(String specialty) {this.specialty = specialty;}

    public int getExperience() {return experience;}
    public void setExperience(int experience) {this.experience = experience;}

    public String getBio() {return bio;}
    public void setBio(String bio) {this.bio = bio;}

    public int getFirstHour() {return firstHour;}
    public void setFirstHour(int firstHour) {this.firstHour = firstHour;}

    public int getLastHour() {return lastHour;}
    public void setLastHour(int lastHour) {this.lastHour = lastHour;}

    public List<Treatment> getTreatments() {return treatments;}
    public void setTreatments(List<Treatment> treatments) {this.treatments = List.copyOf(treatments);}

    public List<LocalTime> workingHours() {
        List<LocalTime> hours = new ArrayList<>();

        for (int hour = firstHour; hour <= lastHour; hour++) {
            if (hour != 13) {
                hours.add(LocalTime.of(hour, 0));
            }
        }

        return hours;
    }
}
