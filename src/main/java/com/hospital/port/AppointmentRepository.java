package com.hospital.port;

import com.hospital.contract.RoleContract;
import com.hospital.domain.entity.Appointment;
import com.hospital.domain.value.AppointmentId;
import com.hospital.domain.value.DoctorId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * ISP + DIP Port for appointment persistence.
 */
@RoleContract(actor = "Appointment Desk")
public interface AppointmentRepository {
    void save(Appointment appointment);
    Optional<Appointment> findById(AppointmentId id);
    List<Appointment> findByDoctorAndDate(DoctorId doctorId, LocalDate date);
    List<Appointment> findAll();
}
