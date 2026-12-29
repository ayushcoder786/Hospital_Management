package com.hospital.policy;

import com.hospital.contract.RoleContract;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.value.Money;
import com.hospital.domain.value.TimeSlot;

import java.math.BigDecimal;

/**
 * Unified Strategy Pattern + LSP Fee Contract (CO2 P04 + CO3 OCP).
 *
 * <p><b>Behavioural Contract:</b>
 * <ul>
 *   <li><b>@pre</b> patient != null, doctor != null, slot != null, appointmentType != null</li>
 *   <li><b>@post</b> returns non-null Money in the exact currency of {@code doctor.getBaseConsultationFee()}</li>
 *   <li><b>@post</b> {@code 0 <= result <= 3 * doctor.getBaseConsultationFee()}</li>
 * </ul>
 */
@RoleContract(actor = "Billing & Finance")
@FunctionalInterface
public interface FeeCalculationPolicy {

    BigDecimal MAX_CONTRACT_MULTIPLIER = new BigDecimal("3.00");

    default String policyName() {
        return getClass().getSimpleName();
    }

    Money calculateFee(Patient patient, Doctor doctor, TimeSlot slot, AppointmentType appointmentType);
}
