package com.hospital.domain.value;

import com.hospital.contract.Contracts;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Immutable value object encapsulating validated patient contact details.
 */
public final class ContactInfo {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9]{10,15}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final String phoneNumber;
    private final String email;
    private final String address;

    public ContactInfo(String phoneNumber, String email, String address) {
        Contracts.requireNonBlank(phoneNumber, "phoneNumber");
        Contracts.requireNonBlank(email, "email");
        Contracts.requireNonBlank(address, "address");

        String cleanPhone = phoneNumber.trim();
        String cleanEmail = email.trim().toLowerCase();
        String cleanAddress = address.trim();

        Contracts.require(PHONE_PATTERN.matcher(cleanPhone).matches(),
                "Invalid phone number: " + phoneNumber);
        Contracts.require(EMAIL_PATTERN.matcher(cleanEmail).matches(),
                "Invalid email address: " + email);

        this.phoneNumber = cleanPhone;
        this.email = cleanEmail;
        this.address = cleanAddress;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getEmail() {
        return email;
    }

    public String getAddress() {
        return address;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ContactInfo other)) return false;
        return phoneNumber.equals(other.phoneNumber)
                && email.equals(other.email)
                && address.equals(other.address);
    }

    @Override
    public int hashCode() {
        return Objects.hash(phoneNumber, email, address);
    }

    @Override
    public String toString() {
        return phoneNumber + " | " + email + " | " + address;
    }
}
