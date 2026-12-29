package com.hospital.pattern.decorator;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.value.Money;
import com.hospital.domain.value.TimeSlot;
import com.hospital.policy.FeeCalculationPolicy;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Concrete Decorator adding hospital GST percentage on top of any {@link FeeCalculationPolicy}
 * while honoring the LSP postcondition upper bound.
 */
public class HospitalGstTaxDecorator extends FeePolicyDecorator {

    private final BigDecimal gstRateFraction;
    private final String gstLabel;

    public HospitalGstTaxDecorator(FeeCalculationPolicy wrapped, BigDecimal gstPercent) {
        super(wrapped);
        Contracts.requireNonNull(gstPercent, "gstPercent");
        Contracts.require(gstPercent.compareTo(BigDecimal.ZERO) >= 0
                        && gstPercent.compareTo(new BigDecimal("50")) <= 0,
                "GST percent must be between 0 and 50: " + gstPercent);
        this.gstRateFraction = gstPercent.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_EVEN);
        this.gstLabel = gstPercent.stripTrailingZeros().toPlainString() + "% GST";
    }

    @Override
    public String policyName() {
        return wrapped.policyName() + " + " + gstLabel;
    }

    @Override
    public Money calculateFee(Patient patient, Doctor doctor, TimeSlot slot, AppointmentType appointmentType) {
        Money subtotal = wrapped.calculateFee(patient, doctor, slot, appointmentType);
        Money tax = subtotal.times(gstRateFraction);
        Money total = subtotal.plus(tax);

        Money maxAllowed = doctor.getBaseConsultationFee().times(MAX_CONTRACT_MULTIPLIER);
        Contracts.ensure(total.compareTo(maxAllowed) <= 0,
                "Decorated fee must stay within FeeCalculationPolicy LSP upper bound");
        return total;
    }
}
