package com.hospital.domain.entity;

import com.hospital.contract.Contracts;
import com.hospital.domain.value.AppointmentId;
import com.hospital.domain.value.BillId;
import com.hospital.domain.value.Money;
import com.hospital.domain.value.PatientId;

import java.time.LocalDateTime;

/**
 * Immutable financial bill/receipt generated for a paid hospital appointment.
 */
public final class ConsultationBill {

    private final BillId billId;
    private final AppointmentId appointmentId;
    private final PatientId patientId;
    private final Money baseConsultationFee;
    private final Money netPayable;
    private final String pricingSummary;
    private final String paymentTransactionId;
    private final LocalDateTime issuedAt;

    public ConsultationBill(
            BillId billId,
            AppointmentId appointmentId,
            PatientId patientId,
            Money baseConsultationFee,
            Money netPayable,
            String pricingSummary,
            String paymentTransactionId) {
        this.billId = Contracts.requireNonNull(billId, "billId");
        this.appointmentId = Contracts.requireNonNull(appointmentId, "appointmentId");
        this.patientId = Contracts.requireNonNull(patientId, "patientId");
        this.baseConsultationFee = Contracts.requireNonNull(baseConsultationFee, "baseConsultationFee");
        this.netPayable = Contracts.requireNonNull(netPayable, "netPayable");
        Contracts.require(baseConsultationFee.getCurrency().equals(netPayable.getCurrency()),
                "Bill base fee and net payable must share currency");
        Contracts.requireNonBlank(pricingSummary, "pricingSummary");
        Contracts.requireNonBlank(paymentTransactionId, "paymentTransactionId");

        this.pricingSummary = pricingSummary.trim();
        this.paymentTransactionId = paymentTransactionId.trim();
        this.issuedAt = LocalDateTime.now();
    }

    public BillId getBillId() {
        return billId;
    }

    public AppointmentId getAppointmentId() {
        return appointmentId;
    }

    public PatientId getPatientId() {
        return patientId;
    }

    public Money getBaseConsultationFee() {
        return baseConsultationFee;
    }

    public Money getNetPayable() {
        return netPayable;
    }

    public String getPricingSummary() {
        return pricingSummary;
    }

    public String getPaymentTransactionId() {
        return paymentTransactionId;
    }

    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    @Override
    public String toString() {
        return "ConsultationBill{id=" + billId + ", appt=" + appointmentId
                + ", base=" + baseConsultationFee + ", net=" + netPayable
                + ", policy='" + pricingSummary + "', txn=" + paymentTransactionId + "}";
    }
}
