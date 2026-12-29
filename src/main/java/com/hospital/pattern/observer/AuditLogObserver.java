package com.hospital.pattern.observer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Concrete Observer recording structured hospital compliance audit events.
 */
public class AuditLogObserver implements AppointmentObserver {

    private final List<String> entries = new ArrayList<>();

    @Override
    public void onEvent(AppointmentEvent event) {
        String entry = switch (event) {
            case AppointmentEvent.AppointmentConfirmed c ->
                    "AUDIT[CONFIRMED] appt=" + c.appointment().getId()
                            + " type=" + c.appointment().getType()
                            + " patient=" + c.patient().getId()
                            + " doctor=" + c.doctor().getId()
                            + " at=" + c.occurredAt();
            case AppointmentEvent.AppointmentRescheduled r ->
                    "AUDIT[RESCHEDULED] appt=" + r.appointment().getId()
                            + " newSlot=" + r.appointment().getSlot()
                            + " at=" + r.occurredAt();
            case AppointmentEvent.AppointmentCompleted d ->
                    "AUDIT[COMPLETED] appt=" + d.appointment().getId()
                            + " notes='" + d.appointment().getClinicalNotes() + "'"
                            + " at=" + d.occurredAt();
            case AppointmentEvent.AppointmentCancelled x ->
                    "AUDIT[CANCELLED] appt=" + x.appointment().getId()
                            + " reason='" + x.reason() + "'"
                            + " at=" + x.occurredAt();
        };
        entries.add(entry);
    }

    public List<String> getEntries() {
        return Collections.unmodifiableList(entries);
    }
}
