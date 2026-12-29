package com.hospital.domain.entity;

import com.hospital.contract.Contracts;
import com.hospital.domain.value.DepartmentId;
import com.hospital.domain.value.DoctorId;
import com.hospital.domain.value.Money;
import com.hospital.domain.value.TimeSlot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Practicing hospital doctor entity with encapsulated schedule slots and fee contracts.
 *
 * <p><b>Class Invariants:</b>
 * <ol>
 *   <li>{@code !baseConsultationFee.isZero()} (consultation fee is strictly positive).</li>
 *   <li>No two {@code TimeSlot} entries in {@code reservedSlots} may overlap on the same date.</li>
 *   <li>Entity identity is defined strictly by {@link DoctorId}.</li>
 * </ol>
 */
public class Doctor {

    private final DoctorId id;
    private String fullName;
    private final Specialization specialization;
    private final DepartmentId departmentId;
    private Money baseConsultationFee;
    private final List<TimeSlot> reservedSlots = new ArrayList<>();

    public Doctor(
            DoctorId id,
            String fullName,
            Specialization specialization,
            DepartmentId departmentId,
            Money baseConsultationFee) {
        this.id = Contracts.requireNonNull(id, "doctorId");
        Contracts.requireNonBlank(fullName, "fullName");
        Contracts.require(fullName.trim().length() >= 2,
                "Doctor name must contain at least 2 characters");
        this.specialization = Contracts.requireNonNull(specialization, "specialization");
        this.departmentId = Contracts.requireNonNull(departmentId, "departmentId");
        this.baseConsultationFee = Contracts.requireNonNull(baseConsultationFee, "baseConsultationFee");
        Contracts.require(!baseConsultationFee.isZero(), "Consultation fee must be greater than zero");

        this.fullName = fullName.trim();
        verifyInvariant();
    }

    public DoctorId getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void rename(String fullName) {
        Contracts.requireNonBlank(fullName, "fullName");
        Contracts.require(fullName.trim().length() >= 2,
                "Doctor name must contain at least 2 characters");
        this.fullName = fullName.trim();
        verifyInvariant();
    }

    public Specialization getSpecialization() {
        return specialization;
    }

    public DepartmentId getDepartmentId() {
        return departmentId;
    }

    public Money getBaseConsultationFee() {
        return baseConsultationFee;
    }

    public void updateConsultationFee(Money newFee) {
        Contracts.requireNonNull(newFee, "newFee");
        Contracts.require(!newFee.isZero(), "Consultation fee must be greater than zero");
        this.baseConsultationFee = newFee;
        verifyInvariant();
    }

    public boolean isAvailable(TimeSlot requestedSlot) {
        Contracts.requireNonNull(requestedSlot, "requestedSlot");
        for (TimeSlot existing : reservedSlots) {
            if (existing.overlapsWith(requestedSlot)) {
                return false;
            }
        }
        return true;
    }

    /**
     * @pre slot != null && isAvailable(slot)
     * @post !isAvailable(slot) && reservedSlots.size() == oldSize + 1
     */
    public void reserveSlot(TimeSlot slot) {
        Contracts.requireNonNull(slot, "slot");
        Contracts.require(isAvailable(slot),
                "Doctor " + id + " already has an overlapping booking for " + slot);
        int oldSize = reservedSlots.size();

        reservedSlots.add(slot);

        Contracts.ensure(reservedSlots.size() == oldSize + 1, "Reserved slot count must increase by 1");
        Contracts.ensure(!isAvailable(slot), "Reserved slot must no longer report available");
        verifyInvariant();
    }

    /**
     * @pre slot != null && reservedSlots.contains(slot)
     * @post !reservedSlots.contains(slot) && reservedSlots.size() == oldSize - 1
     */
    public void releaseSlot(TimeSlot slot) {
        Contracts.requireNonNull(slot, "slot");
        Contracts.require(reservedSlots.contains(slot), "Cannot release unreserved slot: " + slot);
        int oldSize = reservedSlots.size();

        reservedSlots.remove(slot);

        Contracts.ensure(reservedSlots.size() == oldSize - 1, "Reserved slot count must decrease by 1");
        Contracts.ensure(!reservedSlots.contains(slot), "Released slot must be removed");
        verifyInvariant();
    }

    public List<TimeSlot> getReservedSlots() {
        return Collections.unmodifiableList(reservedSlots);
    }

    public void verifyInvariant() {
        Contracts.invariant(!baseConsultationFee.isZero(),
                "Doctor base consultation fee must remain strictly positive");
        for (int i = 0; i < reservedSlots.size(); i++) {
            for (int j = i + 1; j < reservedSlots.size(); j++) {
                Contracts.invariant(!reservedSlots.get(i).overlapsWith(reservedSlots.get(j)),
                        "Doctor schedule invariant violated: overlapping slots");
            }
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Doctor other)) return false;
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Doctor{id=" + id + ", name='" + fullName + "', specialization="
                + specialization + ", fee=" + baseConsultationFee + "}";
    }
}
