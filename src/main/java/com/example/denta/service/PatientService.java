package com.example.denta.service;

import java.nio.charset.StandardCharsets;
import java.util.NoSuchElementException;

import com.example.denta.model.Patient;
import com.example.denta.repository.PatientRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class PatientService {
    private final PatientRepository patients;
    private final PasswordEncoder encoder;

    public PatientService(PatientRepository patients, PasswordEncoder encoder) {
        this.patients = patients;
        this.encoder = encoder;
    }

    public void register(String name, String phone, String password) {
        if (name == null || !name.strip().matches("[\\p{L}][\\p{L} .’'-]{1,79}")) {
            throw new IllegalArgumentException("Укажите имя и фамилию до 80 символов.");
        }
        if (phone == null || !phone.matches("\\+996[0-9]{9}")) {
            throw new IllegalArgumentException("Укажите номер в формате +996 и ещё 9 цифр.");
        }
        if (password == null || password.isBlank() || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Пароль должен содержать от 8 символов до 72 байт.");
        }
        try {
            patients.create(name.strip(), phone, encoder.encode(password));
        } catch (DuplicateKeyException ex) {
            throw new IllegalStateException("Этот номер уже зарегистрирован. Войдите в аккаунт.");
        }
    }

    public Patient patient(String phone) {
        return patients.findByPhone(phone)
                .orElseThrow(() -> new NoSuchElementException("Пациент не найден."));
    }
}
