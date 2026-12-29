package com.hospital.port;

import com.hospital.contract.RoleContract;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Specialization;
import com.hospital.domain.value.DoctorId;

import java.util.List;
import java.util.Optional;

/**
 * ISP + DIP Port for doctor persistence.
 */
@RoleContract(actor = "Doctor Management")
public interface DoctorRepository {
    void save(Doctor doctor);
    Optional<Doctor> findById(DoctorId id);
    List<Doctor> findBySpecialization(Specialization specialization);
    List<Doctor> findAll();
}
