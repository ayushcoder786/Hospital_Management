package com.hospital.pattern.decorator;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.value.Money;
import com.hospital.domain.value.TimeSlot;
import com.hospital.policy.FeeCalculationPolicy;

/**
 * Concrete Decorator adding a flat priority/after-hours desk surcharge onto any
 * {@link FeeCalculationPolicy}. Paired with {@link HospitalGstTaxDecorator}, demonstrates
 * that decorator layer order is observable (tax-before-surcharge != tax-after-surcharge).
 */
public class PriorityBookingFeeDecorator extends FeePolicyDecorator {

    private final Money flatSurcharge;

    public PriorityBookingFeeDecorator(FeeCalculationPolicy wrapped, Money flatSurcharge) {
        super(wrapped);
        this.flatSurcharge = Contracts.requireNonNull(flatSurcharge, "flatSurcharge");
        Contracts.require(!flatSurcharge.isZero(), "Priority surcharge must be > 0");
    }

    @Override
    public String policyName() {
        return wrapped.policyName() + " + PriorityFee(" + flatSurcharge + ")";
    }

    @Override
    public Money calculateFee(Patient patient, Doctor doctor, TimeSlot slot, AppointmentType appointmentType) {
        Money subtotal = wrapped.calculateFee(patient, doctor, slot, appointmentType);
        Money total = subtotal.plus(flatSurcharge);

        Money maxAllowed = doctor.getBaseConsultationFee().times(MAX_CONTRACT_MULTIPLIER);
        Contracts.ensure(total.compareTo(maxAllowed) <= 0,
                "Decorated fee must stay within FeeCalculationPolicy LSP upper bound");
        return total;
    }
}
