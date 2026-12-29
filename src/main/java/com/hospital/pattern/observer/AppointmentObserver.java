package com.hospital.pattern.observer;

import com.hospital.contract.RoleContract;

/**
 * Observer Pattern contract decoupling booking workflows from auditing and notifications.
 */
@RoleContract(actor = "Event Subscribers")
@FunctionalInterface
public interface AppointmentObserver {
    void onEvent(AppointmentEvent event);
}
