package com.hospital.domain.entity;

import com.hospital.contract.Contracts;
import com.hospital.domain.value.AppointmentId;
import com.hospital.domain.value.DepartmentId;
import com.hospital.domain.value.DoctorId;
import com.hospital.domain.value.PatientId;
import com.hospital.domain.value.TimeSlot;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Core aggregate entity representing a scheduled hospital appointment.
 *
 * <p><b>Class Invariants (written as sentences before fields):</b>
 * <ol>
 *   <li>Single-field: {@code id}, {@code patientId}, {@code doctorId}, {@code departmentId},
 *       {@code type}, {@code slot}, {@code state}, and {@code createdAt} are never null.</li>
 *   <li>Single-field: {@code priorityLevel} stays in [1..3] and {@code reasonForVisit} is non-blank.</li>
 *   <li>State-space invariant: illegal states are unrepresentable because state-specific data
 *       (clinical notes / cancellation reason) lives inside the sealed {@link AppointmentState} hierarchy.</li>
 *   <li>Entity identity: two {@code Appointment} instances represent the same entity iff their {@code id} matches.</li>
 * </ol>
 */
public class Appointment {

    private final AppointmentId id;
    private final PatientId patientId;
    private final DoctorId doctorId;
    private final DepartmentId departmentId;
    private final AppointmentType type;
    private TimeSlot slot;
    private final int priorityLevel;
    private final String reasonForVisit;
    private AppointmentState state;
    private final LocalDateTime createdAt;

    public Appointment(
            AppointmentId id,
            PatientId patientId,
            DoctorId doctorId,
            DepartmentId departmentId,
            AppointmentType type,
            TimeSlot slot,
            int priorityLevel,
            String reasonForVisit) {
        this.id = Contracts.requireNonNull(id, "appointmentId");
        this.patientId = Contracts.requireNonNull(patientId, "patientId");
        this.doctorId = Contracts.requireNonNull(doctorId, "doctorId");
        this.departmentId = Contracts.requireNonNull(departmentId, "departmentId");
        this.type = Contracts.requireNonNull(type, "appointmentType");
        this.slot = Contracts.requireNonNull(slot, "slot");
        Contracts.require(priorityLevel >= 1 && priorityLevel <= 3,
                "Priority level must be between 1 and 3: " + priorityLevel);
        Contracts.requireNonBlank(reasonForVisit, "reasonForVisit");

        this.priorityLevel = priorityLevel;
        this.reasonForVisit = reasonForVisit.trim();
        this.state = new AppointmentState.Requested();
        this.createdAt = LocalDateTime.now();
        verifyInvariant();
    }

    public AppointmentId getId() {
        return id;
    }

    public PatientId getPatientId() {
        return patientId;
    }

    public DoctorId getDoctorId() {
        return doctorId;
    }

    public DepartmentId getDepartmentId() {
        return departmentId;
    }

    public AppointmentType getType() {
        return type;
    }

    public TimeSlot getSlot() {
        return slot;
    }

    public int getPriorityLevel() {
        return priorityLevel;
    }

    public String getReasonForVisit() {
        return reasonForVisit;
    }

    public AppointmentState getState() {
        return state;
    }

    public AppointmentStatus getStatus() {
        return switch (state) {
            case AppointmentState.Requested r -> AppointmentStatus.REQUESTED;
            case AppointmentState.Confirmed c -> AppointmentStatus.CONFIRMED;
            case AppointmentState.Completed d -> AppointmentStatus.COMPLETED;
            case AppointmentState.Cancelled x -> AppointmentStatus.CANCELLED;
            case AppointmentState.NoShow n -> AppointmentStatus.NO_SHOW;
        };
    }

    public String getClinicalNotes() {
        return (state instanceof AppointmentState.Completed completed)
                ? completed.clinicalNotes()
                : null;
    }

    public String getCancellationReason() {
        return (state instanceof AppointmentState.Cancelled cancelled)
                ? cancelled.cancellationReason()
                : null;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * @pre state instanceof AppointmentState.Requested
     * @post state instanceof AppointmentState.Confirmed
     */
    public void confirm() {
        Contracts.require(state instanceof AppointmentState.Requested,
                "Only REQUESTED appointments can be confirmed; current=" + getStatus());

        this.state = new AppointmentState.Confirmed();

        Contracts.ensure(getStatus() == AppointmentStatus.CONFIRMED,
                "Status must become CONFIRMED");
        verifyInvariant();
    }

    /**
     * @pre newSlot != null && !newSlot.equals(this.slot)
     * @pre state instanceof Requested || state instanceof Confirmed
     * @post this.slot.equals(newSlot)
     */
    public void reschedule(TimeSlot newSlot) {
        Contracts.requireNonNull(newSlot, "newSlot");
        Contracts.require(state instanceof AppointmentState.Requested
                        || state instanceof AppointmentState.Confirmed,
                "Cannot reschedule appointment in status: " + getStatus());
        Contracts.require(!newSlot.equals(this.slot),
                "New time slot must differ from current slot");

        this.slot = newSlot;

        Contracts.ensure(this.slot.equals(newSlot), "Slot must reflect new time slot");
        verifyInvariant();
    }

    /**
     * @pre state instanceof Confirmed && notes != null && !notes.isBlank()
     * @post state instanceof Completed
     */
    public void complete(String notes) {
        Contracts.require(state instanceof AppointmentState.Confirmed,
                "Only CONFIRMED appointments can be completed; current=" + getStatus());
        Contracts.requireNonBlank(notes, "clinicalNotes");

        this.state = new AppointmentState.Completed(notes.trim(), LocalDateTime.now());

        Contracts.ensure(getStatus() == AppointmentStatus.COMPLETED, "Status must become COMPLETED");
        Contracts.ensure(getClinicalNotes() != null && !getClinicalNotes().isBlank(),
                "Clinical notes must be persisted");
        verifyInvariant();
    }

    /**
     * @pre (state instanceof Requested || state instanceof Confirmed) && reason != null && !reason.isBlank()
     * @post state instanceof Cancelled
     */
    public void cancel(String reason) {
        Contracts.require(state instanceof AppointmentState.Requested
                        || state instanceof AppointmentState.Confirmed,
                "Cannot cancel appointment in terminal status: " + getStatus());
        Contracts.requireNonBlank(reason, "cancellationReason");

        this.state = new AppointmentState.Cancelled(reason.trim(), LocalDateTime.now());

        Contracts.ensure(getStatus() == AppointmentStatus.CANCELLED, "Status must become CANCELLED");
        Contracts.ensure(getCancellationReason() != null && !getCancellationReason().isBlank(),
                "Cancellation reason must be persisted");
        verifyInvariant();
    }

    /**
     * @pre state instanceof Confirmed
     * @post state instanceof NoShow
     */
    public void markNoShow() {
        Contracts.require(state instanceof AppointmentState.Confirmed,
                "Only CONFIRMED appointments can be marked NO_SHOW; current=" + getStatus());

        this.state = new AppointmentState.NoShow(LocalDateTime.now());

        Contracts.ensure(getStatus() == AppointmentStatus.NO_SHOW, "Status must become NO_SHOW");
        verifyInvariant();
    }

    public void verifyInvariant() {
        Contracts.invariant(id != null && state != null && slot != null
                        && reasonForVisit != null && !reasonForVisit.isBlank(),
                "Core appointment invariants violated");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Appointment other)) return false;
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Appointment{id=" + id + ", type=" + type + ", priority=" + priorityLevel
                + ", patient=" + patientId + ", doctor=" + doctorId
                + ", slot=" + slot + ", status=" + getStatus() + "}";
    }
}
