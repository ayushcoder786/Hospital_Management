package com.hospital.adapter;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.Appointment;
import com.hospital.domain.value.AppointmentId;
import com.hospital.domain.value.DoctorId;
import com.hospital.port.AppointmentRepository;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryAppointmentRepository implements AppointmentRepository {
    private final Map<AppointmentId, Appointment> store = new HashMap<>();

    @Override
    public void save(Appointment appointment) {
        Contracts.requireNonNull(appointment, "appointment");
        store.put(appointment.getId(), appointment);
    }

    @Override
    public Optional<Appointment> findById(AppointmentId id) {
        Contracts.requireNonNull(id, "appointmentId");
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Appointment> findByDoctorAndDate(DoctorId doctorId, LocalDate date) {
        Contracts.requireNonNull(doctorId, "doctorId");
        Contracts.requireNonNull(date, "date");
        return store.values().stream()
                .filter(a -> a.getDoctorId().equals(doctorId) && a.getSlot().getDate().equals(date))
                .toList();
    }

    @Override
    public List<Appointment> findAll() {
        return List.copyOf(store.values());
    }
}
