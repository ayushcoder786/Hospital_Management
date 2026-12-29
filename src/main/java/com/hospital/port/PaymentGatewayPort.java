package com.hospital.port;

import com.hospital.contract.RoleContract;
import com.hospital.domain.value.Money;

/**
 * ISP + DIP Port for payment processing.
 */
@RoleContract(actor = "Billing & Finance")
@FunctionalInterface
public interface PaymentGatewayPort {
    PaymentResult charge(String appointmentReference, Money amount, String paymentToken);

    record PaymentResult(boolean success, String transactionId, String message) {
    }
}
