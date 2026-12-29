package com.hospital.policy;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.value.Money;
import com.hospital.domain.value.TimeSlot;

import java.math.BigDecimal;

/**
 * Insurance co-pay policy: insured patients pay 30% co-pay; uninsured pay 100%.
 */
public class InsuranceCoPayPolicy implements FeeCalculationPolicy {

    private static final BigDecimal COPAY_RATE = new BigDecimal("0.30");

    @Override
    public String policyName() {
        return "InsuranceCoPay30";
    }

    @Override
    public Money calculateFee(Patient patient, Doctor doctor, TimeSlot slot, AppointmentType appointmentType) {
        Contracts.requireNonNull(patient, "patient");
        Contracts.requireNonNull(doctor, "doctor");
        Contracts.requireNonNull(slot, "slot");
        Contracts.requireNonNull(appointmentType, "appointmentType");

        Money base = doctor.getBaseConsultationFee();
        Money result = patient.isInsured() ? base.times(COPAY_RATE) : base;

        Contracts.ensure(result.compareTo(Money.zero(base.getCurrency())) >= 0, "Fee cannot be negative");
        Contracts.ensure(result.compareTo(base) <= 0, "Insurance co-pay cannot exceed base fee");
        return result;
    }
}
