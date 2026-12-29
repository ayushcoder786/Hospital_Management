package com.hospital.port;

import com.hospital.contract.RoleContract;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.value.PatientId;

import java.util.List;
import java.util.Optional;

/**
 * ISP + DIP Port for patient persistence.
 */
@RoleContract(actor = "Patient Registry")
public interface PatientRepository {
    void save(Patient patient);
    Optional<Patient> findById(PatientId id);
    List<Patient> findAll();
}
