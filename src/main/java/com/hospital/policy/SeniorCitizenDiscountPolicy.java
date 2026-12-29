package com.hospital.policy;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.value.Money;
import com.hospital.domain.value.TimeSlot;

import java.math.BigDecimal;

/**
 * Senior-citizen concession policy: 25% discount when patient is >= 60 on the appointment date.
 */
public class SeniorCitizenDiscountPolicy implements FeeCalculationPolicy {

    private static final BigDecimal SENIOR_RATE = new BigDecimal("0.75");

    @Override
    public String policyName() {
        return "SeniorCitizen25Off";
    }

    @Override
    public Money calculateFee(Patient patient, Doctor doctor, TimeSlot slot, AppointmentType appointmentType) {
        Contracts.requireNonNull(patient, "patient");
        Contracts.requireNonNull(doctor, "doctor");
        Contracts.requireNonNull(slot, "slot");
        Contracts.requireNonNull(appointmentType, "appointmentType");

        Money base = doctor.getBaseConsultationFee();
        Money result = patient.isSeniorCitizenOn(slot.getDate())
                ? base.times(SENIOR_RATE)
                : base;

        Contracts.ensure(result.compareTo(Money.zero(base.getCurrency())) >= 0, "Fee cannot be negative");
        Contracts.ensure(result.compareTo(base) <= 0, "Senior citizen fee cannot exceed base fee");
        return result;
    }
}
