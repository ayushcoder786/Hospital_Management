package com.hospital.policy;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.value.Money;
import com.hospital.domain.value.TimeSlot;

import java.math.BigDecimal;

/**
 * Standard OPD consultation fee policy (100% for standard/emergency, 60% for follow-ups).
 */
public class StandardConsultationPolicy implements FeeCalculationPolicy {

    private static final BigDecimal FOLLOW_UP_RATE = new BigDecimal("0.60");

    @Override
    public String policyName() {
        return "StandardConsultation";
    }

    @Override
    public Money calculateFee(Patient patient, Doctor doctor, TimeSlot slot, AppointmentType appointmentType) {
        Contracts.requireNonNull(patient, "patient");
        Contracts.requireNonNull(doctor, "doctor");
        Contracts.requireNonNull(slot, "slot");
        Contracts.requireNonNull(appointmentType, "appointmentType");

        Money base = doctor.getBaseConsultationFee();
        Money result = (appointmentType == AppointmentType.FOLLOW_UP)
                ? base.times(FOLLOW_UP_RATE)
                : base;

        Contracts.ensure(result.getCurrency().equals(base.getCurrency()), "Currency must match base fee");
        Contracts.ensure(result.compareTo(base.times(MAX_CONTRACT_MULTIPLIER)) <= 0,
                "Fee must respect upper bound");
        return result;
    }
}
