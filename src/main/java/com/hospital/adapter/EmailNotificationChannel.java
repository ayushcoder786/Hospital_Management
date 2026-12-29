package com.hospital.adapter;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.Patient;
import com.hospital.port.NotificationChannel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Email notification adapter adhering strictly to {@link NotificationChannel} LSP contract.
 */
public class EmailNotificationChannel implements NotificationChannel {

    private final List<DeliveryReceipt> sentReceipts = new ArrayList<>();

    @Override
    public DeliveryReceipt send(Patient recipient, String subject, String message) {
        Contracts.requireNonNull(recipient, "recipient");
        Contracts.requireNonBlank(subject, "subject");
        Contracts.requireNonBlank(message, "message");

        DeliveryReceipt receipt = new DeliveryReceipt(
                "EMAIL",
                recipient.getContactInfo().getEmail(),
                subject.trim(),
                message.trim()
        );
        sentReceipts.add(receipt);

        Contracts.ensure(receipt.getDestination().equals(recipient.getContactInfo().getEmail()),
                "Email destination must match patient email");
        return receipt;
    }

    public List<DeliveryReceipt> getSentReceipts() {
        return Collections.unmodifiableList(sentReceipts);
    }
}
