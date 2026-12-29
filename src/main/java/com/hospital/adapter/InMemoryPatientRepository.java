package com.hospital.adapter;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.value.PatientId;
import com.hospital.port.PatientRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryPatientRepository implements PatientRepository {
    private final Map<PatientId, Patient> store = new HashMap<>();

    @Override
    public void save(Patient patient) {
        Contracts.requireNonNull(patient, "patient");
        store.put(patient.getId(), patient);
    }

    @Override
    public Optional<Patient> findById(PatientId id) {
        Contracts.requireNonNull(id, "patientId");
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Patient> findAll() {
        return List.copyOf(store.values());
    }
}
