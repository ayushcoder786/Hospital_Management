package com.hospital.service;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.ConsultationBill;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.value.BillId;
import com.hospital.domain.value.Money;
import com.hospital.policy.FeeCalculationPolicy;
import com.hospital.port.PaymentGatewayPort;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Single Responsibility (SRP) + Open/Closed (OCP) + Dependency Inversion (DIP):
 * Computes consultation charges using any injected {@link FeeCalculationPolicy} (Strategy/Decorator)
 * and processes payments via {@link PaymentGatewayPort}.
 */
public class BillingService {

    private final PaymentGatewayPort paymentGateway;
    private final AtomicInteger billSequence = new AtomicInteger(5000);

    public BillingService(PaymentGatewayPort paymentGateway) {
        this.paymentGateway = Contracts.requireNonNull(paymentGateway, "paymentGateway");
    }

    public ConsultationBill generateAndPayBill(
            Appointment appointment,
            Patient patient,
            Doctor doctor,
            FeeCalculationPolicy feePolicy,
            String paymentToken) {
        Contracts.requireNonNull(appointment, "appointment");
        Contracts.requireNonNull(patient, "patient");
        Contracts.requireNonNull(doctor, "doctor");
        Contracts.requireNonNull(feePolicy, "feePolicy");

        Money netPayable = feePolicy.calculateFee(
                patient, doctor, appointment.getSlot(), appointment.getType());
        PaymentGatewayPort.PaymentResult result =
                paymentGateway.charge(appointment.getId().getValue(), netPayable, paymentToken);
        if (!result.success()) {
            throw new IllegalStateException(
                    "Payment rejected for " + appointment.getId() + ": " + result.message());
        }

        BillId billId = BillId.of("BILL-" + billSequence.incrementAndGet());
        ConsultationBill bill = new ConsultationBill(
                billId,
                appointment.getId(),
                patient.getId(),
                doctor.getBaseConsultationFee(),
                netPayable,
                feePolicy.policyName(),
                result.transactionId()
        );

        Contracts.ensure(bill.getNetPayable().equals(netPayable),
                "Issued bill netPayable must equal calculated policy fee");
        return bill;
    }
}
