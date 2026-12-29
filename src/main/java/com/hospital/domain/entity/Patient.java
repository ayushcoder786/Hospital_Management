package com.hospital.domain.entity;

import com.hospital.contract.Contracts;
import com.hospital.domain.value.ContactInfo;
import com.hospital.domain.value.PatientId;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Registered hospital patient entity combining encapsulation, defensive copying,
 * typed {@link PatientId}, PECS collection methods, and entity identity equality.
 *
 * <p><b>Class Invariants:</b>
 * <ol>
 *   <li>{@code id != null} and {@code fullName.trim().length() >= 2}</li>
 *   <li>Temporal invariant: {@code !dateOfBirth.isAfter(LocalDate.now())}</li>
 *   <li>Entity identity is defined strictly by {@link PatientId}.</li>
 * </ol>
 */
public class Patient {

    private static final Set<String> VALID_BLOOD_GROUPS = Set.of(
            "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"
    );

    private final PatientId id;
    private String fullName;
    private final LocalDate dateOfBirth;
    private final String bloodGroup;
    private ContactInfo contactInfo;
    private final boolean insured;
    private final List<String> allergies = new ArrayList<>();

    public Patient(
            PatientId id,
            String fullName,
            LocalDate dateOfBirth,
            String bloodGroup,
            ContactInfo contactInfo,
            boolean insured,
            List<String> initialAllergies) {
        this.id = Contracts.requireNonNull(id, "patientId");
        Contracts.requireNonBlank(fullName, "fullName");
        Contracts.require(fullName.trim().length() >= 2,
                "Patient name must contain at least 2 characters");
        this.dateOfBirth = Contracts.requireNonNull(dateOfBirth, "dateOfBirth");
        Contracts.require(!dateOfBirth.isAfter(LocalDate.now()),
                "Date of birth cannot be in the future: " + dateOfBirth);

        Contracts.requireNonBlank(bloodGroup, "bloodGroup");
        String normalizedBlood = bloodGroup.trim().toUpperCase();
        Contracts.require(VALID_BLOOD_GROUPS.contains(normalizedBlood),
                "Invalid blood group: " + bloodGroup);

        this.fullName = fullName.trim();
        this.bloodGroup = normalizedBlood;
        this.contactInfo = Contracts.requireNonNull(contactInfo, "contactInfo");
        this.insured = insured;

        if (initialAllergies != null) {
            for (String allergy : initialAllergies) {
                addAllergy(allergy);
            }
        }
        verifyInvariant();
    }

    public PatientId getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public void rename(String fullName) {
        Contracts.requireNonBlank(fullName, "fullName");
        Contracts.require(fullName.trim().length() >= 2,
                "Patient name must contain at least 2 characters");
        this.fullName = fullName.trim();
        verifyInvariant();
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    /**
     * @pre referenceDate != null && !referenceDate.isBefore(dateOfBirth)
     * @post result >= 0
     */
    public int getAgeOn(LocalDate referenceDate) {
        Contracts.requireNonNull(referenceDate, "referenceDate");
        Contracts.require(!referenceDate.isBefore(dateOfBirth),
                "Reference date cannot precede date of birth");
        int age = Period.between(dateOfBirth, referenceDate).getYears();
        Contracts.ensure(age >= 0, "Age must be non-negative");
        return age;
    }

    public boolean isSeniorCitizenOn(LocalDate referenceDate) {
        return getAgeOn(referenceDate) >= 60;
    }

    public String getBloodGroup() {
        return bloodGroup;
    }

    public ContactInfo getContactInfo() {
        return contactInfo;
    }

    public void updateContactInfo(ContactInfo newContactInfo) {
        this.contactInfo = Contracts.requireNonNull(newContactInfo, "newContactInfo");
    }

    public boolean isInsured() {
        return insured;
    }

    public void addAllergy(String allergy) {
        Contracts.requireNonBlank(allergy, "allergy");
        String clean = allergy.trim();
        if (!allergies.contains(clean)) {
            allergies.add(clean);
        }
    }

    /**
     * PECS (Producer-Extends): accepts any collection producing {@code String} subtypes.
     */
    public void addAllergies(Collection<? extends String> producer) {
        Contracts.requireNonNull(producer, "allergiesProducer");
        for (String allergy : producer) {
            addAllergy(allergy);
        }
    }

    /**
     * PECS (Consumer-Super): safely exports allergies into any compatible target sink.
     */
    public void copyAllergiesInto(Collection<? super String> consumer) {
        Contracts.requireNonNull(consumer, "allergiesConsumer");
        consumer.addAll(allergies);
    }

    public List<String> getAllergies() {
        return Collections.unmodifiableList(allergies);
    }

    public void verifyInvariant() {
        Contracts.invariant(id != null, "PatientId invariant violated");
        Contracts.invariant(fullName != null && fullName.length() >= 2, "Patient name invariant violated");
        Contracts.invariant(dateOfBirth != null && !dateOfBirth.isAfter(LocalDate.now()),
                "Patient DOB invariant violated");
        Contracts.invariant(contactInfo != null, "ContactInfo invariant violated");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Patient other)) return false;
        return id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Patient{id=" + id + ", name='" + fullName + "', bloodGroup=" + bloodGroup
                + ", insured=" + insured + "}";
    }
}
