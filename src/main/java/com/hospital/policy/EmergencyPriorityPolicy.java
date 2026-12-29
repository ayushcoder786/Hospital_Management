package com.hospital.policy;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.value.Money;
import com.hospital.domain.value.TimeSlot;

import java.math.BigDecimal;

/**
 * Emergency priority consultation policy charging 1.5x base consultation fee.
 */
public class EmergencyPriorityPolicy implements FeeCalculationPolicy {

    private static final BigDecimal EMERGENCY_RATE = new BigDecimal("1.50");

    @Override
    public String policyName() {
        return "EmergencyPriority150";
    }

    @Override
    public Money calculateFee(Patient patient, Doctor doctor, TimeSlot slot, AppointmentType appointmentType) {
        Contracts.requireNonNull(patient, "patient");
        Contracts.requireNonNull(doctor, "doctor");
        Contracts.requireNonNull(slot, "slot");
        Contracts.requireNonNull(appointmentType, "appointmentType");

        Money base = doctor.getBaseConsultationFee();
        Money result = base.times(EMERGENCY_RATE);

        Contracts.ensure(result.compareTo(base) >= 0, "Emergency fee must be >= base fee");
        Contracts.ensure(result.compareTo(base.times(MAX_CONTRACT_MULTIPLIER)) <= 0,
                "Emergency fee must obey LSP upper bound");
        return result;
    }
}
