package com.hospital.domain.entity;

import com.hospital.contract.Contracts;
import com.hospital.domain.value.DepartmentId;
import com.hospital.domain.value.DoctorId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Hospital clinical department entity encapsulating assigned doctors and floor constraints.
 *
 * <p><b>Class Invariants:</b>
 * <ol>
 *   <li>{@code id != null} and {@code name != null && !name.isBlank()}</li>
 *   <li>{@code 0 <= floorNumber <= 30}</li>
 *   <li>Entity identity equals {@code id}; {@code assignedDoctors} never leaks mutability.</li>
 * </ol>
 */
public class Department {

    private final DepartmentId id;
    private String name;
    private int floorNumber;
    private final List<DoctorId> assignedDoctors = new ArrayList<>();

    public Department(DepartmentId id, String name, int floorNumber) {
        this.id = Contracts.requireNonNull(id, "departmentId");
        rename(name);
        relocateToFloor(floorNumber);
        verifyInvariant();
    }

    public DepartmentId getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void rename(String name) {
        Contracts.requireNonBlank(name, "departmentName");
        this.name = name.trim();
        verifyInvariant();
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public void relocateToFloor(int floorNumber) {
        Contracts.require(floorNumber >= 0 && floorNumber <= 30,
                "Floor number must be between 0 and 30: " + floorNumber);
        this.floorNumber = floorNumber;
        verifyInvariant();
    }

    public void assignDoctor(DoctorId doctorId) {
        Contracts.requireNonNull(doctorId, "doctorId");
        if (!assignedDoctors.contains(doctorId)) {
            assignedDoctors.add(doctorId);
        }
    }

    public boolean removeDoctor(DoctorId doctorId) {
        Contracts.requireNonNull(doctorId, "doctorId");
        return assignedDoctors.remove(doctorId);
    }

    public List<DoctorId> getAssignedDoctors() {
        return Collections.unmodifiableList(assignedDoctors);
    }

    public void verifyInvariant() {
        Contracts.invariant(id != null, "DepartmentId must not be null");
        Contracts.invariant(name != null && !name.isBlank(), "Department name must not be blank");
        Contracts.invariant(floorNumber >= 0 && floorNumber <= 30, "Department floor out of bounds");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Department other)) return false;
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Department{id=" + id + ", name='" + name + "', floor=" + floorNumber
                + ", doctors=" + assignedDoctors.size() + "}";
    }
}
