package com.hospital.port;

import com.hospital.contract.Contracts;
import com.hospital.contract.RoleContract;
import com.hospital.domain.entity.Patient;

import java.time.LocalDateTime;

/**
 * ISP + DIP + LSP Port for outbound patient notifications.
 *
 * <p><b>Behavioural Contract:</b>
 * <ul>
 *   <li><b>@pre</b> recipient != null, subject != blank, message != blank</li>
 *   <li><b>@post</b> returns non-null {@link DeliveryReceipt}</li>
 * </ul>
 */
@RoleContract(actor = "Patient Communications")
@FunctionalInterface
public interface NotificationChannel {

    DeliveryReceipt send(Patient recipient, String subject, String message);

    final class DeliveryReceipt {
        private final String channelName;
        private final String destination;
        private final String subject;
        private final String message;
        private final LocalDateTime sentAt;

        public DeliveryReceipt(String channelName, String destination, String subject, String message) {
            Contracts.requireNonBlank(channelName, "channelName");
            Contracts.requireNonBlank(destination, "destination");
            Contracts.requireNonBlank(subject, "subject");
            Contracts.requireNonBlank(message, "message");
            this.channelName = channelName;
            this.destination = destination;
            this.subject = subject;
            this.message = message;
            this.sentAt = LocalDateTime.now();
        }

        public String getChannelName() {
            return channelName;
        }

        public String getDestination() {
            return destination;
        }

        public String getSubject() {
            return subject;
        }

        public String getMessage() {
            return message;
        }

        public LocalDateTime getSentAt() {
            return sentAt;
        }

        @Override
        public String toString() {
            return "[" + channelName + " -> " + destination + "] " + subject + ": " + message;
        }
    }
}
