package com.hospital.adapter;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Specialization;
import com.hospital.domain.value.DoctorId;
import com.hospital.port.DoctorRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryDoctorRepository implements DoctorRepository {
    private final Map<DoctorId, Doctor> store = new HashMap<>();

    @Override
    public void save(Doctor doctor) {
        Contracts.requireNonNull(doctor, "doctor");
        store.put(doctor.getId(), doctor);
    }

    @Override
    public Optional<Doctor> findById(DoctorId id) {
        Contracts.requireNonNull(id, "doctorId");
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Doctor> findBySpecialization(Specialization specialization) {
        Contracts.requireNonNull(specialization, "specialization");
        return store.values().stream()
                .filter(d -> d.getSpecialization().equals(specialization))
                .toList();
    }

    @Override
    public List<Doctor> findAll() {
        return List.copyOf(store.values());
    }
}
