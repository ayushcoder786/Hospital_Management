package com.hospital.adapter;

import com.hospital.contract.Contracts;
import com.hospital.domain.value.Money;
import com.hospital.port.PaymentGatewayPort;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Structural Adapter Pattern: defends the hospital domain vocabulary ({@link Money},
 * {@link PaymentResult}) by translating into an external gateway SDK's raw minor-unit API.
 */
public class CardPaymentGatewayAdapter implements PaymentGatewayPort {

    private final ExternalCardSdk externalSdk = new ExternalCardSdk();

    @Override
    public PaymentResult charge(String appointmentReference, Money amount, String paymentToken) {
        Contracts.requireNonBlank(appointmentReference, "appointmentReference");
        Contracts.requireNonNull(amount, "amount");

        String rawResponse = externalSdk.authorizeMinorUnits(
                amount.getMinorUnits(),
                amount.getCurrency().getCurrencyCode(),
                paymentToken
        );

        if (rawResponse.startsWith("ERR:")) {
            return new PaymentResult(false, "", rawResponse.substring(4));
        }
        String txnId = rawResponse.substring(3);
        return new PaymentResult(true, txnId, "Charged " + amount + " for " + appointmentReference);
    }

    /**
     * Simulated external card processor SDK speaking raw primitive types rather than domain types.
     */
    private static final class ExternalCardSdk {
        private final AtomicInteger sequence = new AtomicInteger(1000);

        String authorizeMinorUnits(long minorUnits, String isoCurrency, String cardToken) {
            if (cardToken == null || cardToken.trim().length() < 4) {
                return "ERR:Invalid payment token";
            }
            if (minorUnits <= 0 || isoCurrency == null) {
                return "ERR:Invalid charge parameters";
            }
            return "OK:TXN-CARD-" + sequence.incrementAndGet();
        }
    }
}
