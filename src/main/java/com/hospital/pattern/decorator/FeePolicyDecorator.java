package com.hospital.pattern.decorator;

import com.hospital.contract.Contracts;
import com.hospital.policy.FeeCalculationPolicy;

/**
 * Decorator Pattern base class wrapping any {@link FeeCalculationPolicy} to layer
 * tax or facility surcharges without modifying existing policies (OCP).
 */
public abstract class FeePolicyDecorator implements FeeCalculationPolicy {

    protected final FeeCalculationPolicy wrapped;

    protected FeePolicyDecorator(FeeCalculationPolicy wrapped) {
        this.wrapped = Contracts.requireNonNull(wrapped, "wrappedPolicy");
    }
}
