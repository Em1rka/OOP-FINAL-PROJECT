package com.example.denta.repository;

import java.util.Optional;
import com.example.denta.model.Patient;

public interface PatientRepository {
    void create(String name, String phone, String passwordHash);
    Optional<Patient> findByPhone(String phone);
    Optional<String> passwordHash(String phone);
}
