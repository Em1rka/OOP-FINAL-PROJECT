package com.example.denta.repository;

import java.util.List;
import java.util.Optional;

import com.example.denta.model.Doctor;
import com.example.denta.model.Treatment;

public interface CatalogRepository {
    List<Doctor> doctors();
    List<Treatment> treatments();
    Optional<Treatment> lockTreatment(int id);
    int create(String name, int fee, List<Integer> doctorIds);
    void update(int id, String name, int fee, List<Integer> doctorIds);
    void delete(int id);
    List<Integer> lockDoctorIds();
}
