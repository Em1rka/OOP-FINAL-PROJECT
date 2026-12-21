package com.example.denta.service;

import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;

import com.example.denta.model.Doctor;
import com.example.denta.model.Offer;
import com.example.denta.model.Treatment;
import com.example.denta.repository.CatalogRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {
    private final CatalogRepository catalog;

    public CatalogService(CatalogRepository catalog) {
        this.catalog = catalog;
    }

    public List<Treatment> treatments() {
        return catalog.treatments();
    }

    @Transactional
    public int create(Offer offer) {
        validate(offer);
        try {
            return catalog.create(offer.getName().strip(), offer.getFee(), offer.getDoctorIds());
        } catch (DuplicateKeyException ex) {
            throw duplicate();
        }
    }

    @Transactional
    public void update(int id, Offer offer) {
        validate(offer);
        requireTreatment(id);
        try {
            catalog.update(id, offer.getName().strip(), offer.getFee(), offer.getDoctorIds());
        } catch (DuplicateKeyException ex) {
            throw duplicate();
        }
        checkCoverage();
    }

    @Transactional
    public void delete(int id) {
        catalog.lockDoctorIds();
        requireTreatment(id);
        try {
            catalog.delete(id);
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalStateException("Услуга есть в истории записей. Удалить её нельзя.");
        }
        checkCoverage();
    }

    private void validate(Offer offer) {
        if (offer.getName() == null || offer.getName().strip().length() < 2 || offer.getName().strip().length() > 80
                || offer.getFee() < 1 || offer.getFee() > 1_000_000) {
            throw new IllegalArgumentException("Проверьте название услуги и цену от 1 до 1 000 000 сом.");
        }
        List<Integer> ids = offer.getDoctorIds();
        if (ids == null || ids.isEmpty() || ids.size() != new HashSet<>(ids).size()
                || !catalog.lockDoctorIds().containsAll(ids)) {
            throw new IllegalArgumentException("Выберите врачей из списка без повторов.");
        }
    }

    private void checkCoverage() {
        for (Doctor doctor : catalog.doctors()) {
            if (doctor.getTreatments().isEmpty()) {
                throw new IllegalStateException("У каждого врача должна остаться хотя бы одна услуга.");
            }
        }
    }

    private void requireTreatment(int id) {
        if (catalog.lockTreatment(id).isEmpty()) {
            throw new NoSuchElementException("Услуга не найдена.");
        }
    }

    private IllegalStateException duplicate() {
        return new IllegalStateException("Услуга с таким названием уже существует.");
    }
}
