package com.hospital.legacy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BEFORE-REFACTORING REFERENCE (CO3 P06 God Class Baseline):
 * Demonstrates the monolithic anti-pattern refactored into the clean architecture under
 * {@code com.hospital.domain}, {@code com.hospital.policy}, {@code com.hospital.port},
 * {@code com.hospital.pattern}, {@code com.hospital.service}, and {@code com.hospital.facade}.
 *
 * <p>Design flaws intentionally illustrated here:
 * <ul>
 *   <li>Low cohesion & SRP violation: mixes storage, scheduling, pricing, tax, billing, email, and logging.</li>
 *   <li>OCP violation: hardcoded {@code if/else} chain on {@code feeType} string.</li>
 *   <li>DIP violation & tight coupling: direct {@code HashMap} storage and hardcoded console/string formatting.</li>
 *   <li>Weak typing & mutability: raw {@code String} IDs and floating-scale {@code BigDecimal} invoices.</li>
 * </ul>
 */
public class MonolithicHospitalManager {

    private final Map<String, String> patientNames = new HashMap<>();
    private final Map<String, String> patientEmails = new HashMap<>();
    private final Map<String, String> doctorNames = new HashMap<>();
    private final Map<String, BigDecimal> doctorFees = new HashMap<>();
    private final Map<String, List<String>> doctorBookedSlots = new HashMap<>();
    private final List<String> appointments = new ArrayList<>();
    private final List<String> invoices = new ArrayList<>();
    private final List<String> auditLog = new ArrayList<>();

    public void registerPatient(String id, String name, String email) {
        patientNames.put(id, name);
        patientEmails.put(id, email);
        auditLog.add("Registered patient " + id);
    }

    public void registerDoctor(String id, String name, BigDecimal baseFee) {
        doctorNames.put(id, name);
        doctorFees.put(id, baseFee);
        doctorBookedSlots.put(id, new ArrayList<>());
        auditLog.add("Registered doctor " + id);
    }

    public String bookAndChargeAndNotify(
            String appointmentId,
            String patientId,
            String doctorId,
            LocalDate date,
            String slotLabel,
            String feeType,
            String cardNumber) {
        if (!patientNames.containsKey(patientId) || !doctorNames.containsKey(doctorId)) {
            throw new IllegalArgumentException("Unknown patient or doctor");
        }

        String slotKey = date + "_" + slotLabel;
        List<String> booked = doctorBookedSlots.get(doctorId);
        if (booked.contains(slotKey)) {
            throw new IllegalStateException("Slot already booked: " + slotKey);
        }
        booked.add(slotKey);

        BigDecimal base = doctorFees.get(doctorId);
        BigDecimal finalFee;
        if ("INSURANCE".equalsIgnoreCase(feeType)) {
            finalFee = base.multiply(new BigDecimal("0.30"));
        } else if ("EMERGENCY".equalsIgnoreCase(feeType)) {
            finalFee = base.multiply(new BigDecimal("1.50"));
        } else {
            finalFee = base;
        }
        BigDecimal totalWithGst = finalFee.multiply(new BigDecimal("1.05"));

        if (cardNumber == null || cardNumber.length() < 4) {
            throw new IllegalArgumentException("Invalid card");
        }
        invoices.add(appointmentId + ":INR " + totalWithGst);
        appointments.add(appointmentId + ":" + patientId + "->" + doctorId + "@" + slotKey);
        auditLog.add("EMAIL_TO=" + patientEmails.get(patientId) + " APPT=" + appointmentId + " TOTAL=" + totalWithGst);
        return appointmentId;
    }

    public List<String> getInvoices() {
        return List.copyOf(invoices);
    }

    public int getAuditLogCount() {
        return auditLog.size();
    }
}
