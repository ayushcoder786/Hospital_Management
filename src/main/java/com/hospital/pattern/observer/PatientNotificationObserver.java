package com.hospital.pattern.observer;

import com.hospital.contract.Contracts;
import com.hospital.port.NotificationChannel;

/**
 * Concrete Observer depending solely on {@link NotificationChannel} abstraction (DIP + LSP).
 */
public class PatientNotificationObserver implements AppointmentObserver {

    private final NotificationChannel notificationChannel;

    public PatientNotificationObserver(NotificationChannel notificationChannel) {
        this.notificationChannel = Contracts.requireNonNull(notificationChannel, "notificationChannel");
    }

    @Override
    public void onEvent(AppointmentEvent event) {
        switch (event) {
            case AppointmentEvent.AppointmentConfirmed c -> notificationChannel.send(
                    c.patient(),
                    "Appointment Confirmed: " + c.appointment().getId(),
                    "Dear " + c.patient().getFullName() + ", your " + c.appointment().getType()
                            + " consultation with " + c.doctor().getFullName()
                            + " is confirmed for " + c.appointment().getSlot()
            );
            case AppointmentEvent.AppointmentRescheduled r -> notificationChannel.send(
                    r.patient(),
                    "Appointment Rescheduled: " + r.appointment().getId(),
                    "Dear " + r.patient().getFullName() + ", your appointment with "
                            + r.doctor().getFullName() + " moved to " + r.appointment().getSlot()
            );
            case AppointmentEvent.AppointmentCompleted d -> notificationChannel.send(
                    d.patient(),
                    "Consultation Summary: " + d.appointment().getId(),
                    "Dear " + d.patient().getFullName() + ", your visit with "
                            + d.doctor().getFullName() + " is completed."
            );
            case AppointmentEvent.AppointmentCancelled x -> notificationChannel.send(
                    x.patient(),
                    "Appointment Cancelled: " + x.appointment().getId(),
                    "Dear " + x.patient().getFullName() + ", your appointment "
                            + x.appointment().getId() + " was cancelled. Reason: " + x.reason()
            );
        }
    }
}
