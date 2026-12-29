package com.hospital.service;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.AppointmentStatus;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.value.AppointmentId;
import com.hospital.domain.value.DoctorId;
import com.hospital.domain.value.PatientId;
import com.hospital.domain.value.TimeSlot;
import com.hospital.pattern.factory.AppointmentFactory;
import com.hospital.pattern.observer.AppointmentEvent;
import com.hospital.pattern.observer.AppointmentObserver;
import com.hospital.port.AppointmentRepository;
import com.hospital.port.DoctorRepository;
import com.hospital.port.PatientRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * Single Responsibility (SRP) + Dependency Inversion (DIP) + Observer Publisher:
 * Coordinates appointment booking, rescheduling, completion, and cancellation.
 */
public class AppointmentBookingService {

    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final ScheduleValidationService scheduleValidationService;
    private final AppointmentFactory appointmentFactory;
    private final List<AppointmentObserver> observers;

    public AppointmentBookingService(
            PatientRepository patientRepository,
            DoctorRepository doctorRepository,
            AppointmentRepository appointmentRepository,
            ScheduleValidationService scheduleValidationService,
            AppointmentFactory appointmentFactory,
            List<AppointmentObserver> observers) {
        this.patientRepository = Contracts.requireNonNull(patientRepository, "patientRepository");
        this.doctorRepository = Contracts.requireNonNull(doctorRepository, "doctorRepository");
        this.appointmentRepository = Contracts.requireNonNull(appointmentRepository, "appointmentRepository");
        this.scheduleValidationService = Contracts.requireNonNull(scheduleValidationService, "scheduleValidationService");
        this.appointmentFactory = Contracts.requireNonNull(appointmentFactory, "appointmentFactory");
        this.observers = List.copyOf(Contracts.requireNonNull(observers, "observers"));
    }

    /**
     * @post returned Appointment has status CONFIRMED and slot is reserved on doctor
     */
    public Appointment bookAppointment(
            PatientId patientId,
            DoctorId doctorId,
            AppointmentType type,
            LocalDate date,
            LocalTime startTime,
            String reasonForVisit) {
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found: " + patientId));
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found: " + doctorId));

        Appointment appointment = appointmentFactory.createAppointment(
                patient, doctor, type, date, startTime, reasonForVisit);
        scheduleValidationService.validateSlot(doctor, appointment.getSlot());

        doctor.reserveSlot(appointment.getSlot());
        appointment.confirm();
        doctorRepository.save(doctor);
        appointmentRepository.save(appointment);

        Contracts.ensure(appointment.getStatus() == AppointmentStatus.CONFIRMED,
                "Booked appointment must become CONFIRMED");
        Contracts.ensure(!doctor.isAvailable(appointment.getSlot()),
                "Doctor schedule must reserve booked slot");

        publish(new AppointmentEvent.AppointmentConfirmed(appointment, patient, doctor, LocalDateTime.now()));
        return appointment;
    }

    public Appointment rescheduleAppointment(AppointmentId appointmentId, TimeSlot newSlot) {
        Contracts.requireNonNull(appointmentId, "appointmentId");
        Contracts.requireNonNull(newSlot, "newSlot");

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found: " + appointmentId));
        Patient patient = patientRepository.findById(appointment.getPatientId()).orElseThrow();
        Doctor doctor = doctorRepository.findById(appointment.getDoctorId()).orElseThrow();

        TimeSlot previousSlot = appointment.getSlot();
        doctor.releaseSlot(previousSlot);
        try {
            scheduleValidationService.validateSlot(doctor, newSlot);
            doctor.reserveSlot(newSlot);
            appointment.reschedule(newSlot);
        } catch (RuntimeException ex) {
            // Restore previous reservation if validation or reschedule fails
            doctor.reserveSlot(previousSlot);
            throw ex;
        }

        doctorRepository.save(doctor);
        appointmentRepository.save(appointment);

        publish(new AppointmentEvent.AppointmentRescheduled(appointment, patient, doctor, LocalDateTime.now()));
        return appointment;
    }

    public void completeAppointment(AppointmentId appointmentId, String clinicalNotes) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found: " + appointmentId));
        Patient patient = patientRepository.findById(appointment.getPatientId()).orElseThrow();
        Doctor doctor = doctorRepository.findById(appointment.getDoctorId()).orElseThrow();

        appointment.complete(clinicalNotes);
        appointmentRepository.save(appointment);

        publish(new AppointmentEvent.AppointmentCompleted(appointment, patient, doctor, LocalDateTime.now()));
    }

    /**
     * @post appointment status is CANCELLED and doctor slot is released
     */
    public void cancelAppointment(AppointmentId appointmentId, String reason) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found: " + appointmentId));
        Patient patient = patientRepository.findById(appointment.getPatientId()).orElseThrow();
        Doctor doctor = doctorRepository.findById(appointment.getDoctorId()).orElseThrow();

        appointment.cancel(reason);
        doctor.releaseSlot(appointment.getSlot());
        doctorRepository.save(doctor);
        appointmentRepository.save(appointment);

        Contracts.ensure(appointment.getStatus() == AppointmentStatus.CANCELLED,
                "Appointment status must become CANCELLED");
        Contracts.ensure(doctor.isAvailable(appointment.getSlot()),
                "Doctor slot must be released upon cancellation");

        publish(new AppointmentEvent.AppointmentCancelled(
                appointment, patient, doctor, reason, LocalDateTime.now()));
    }

    /**
     * Synchronous, ordered, failure-isolated event publication:
     * a failing downstream observer does not prevent remaining observers (such as audit logs)
     * from receiving the immutable {@link AppointmentEvent} snapshot.
     */
    private void publish(AppointmentEvent event) {
        for (AppointmentObserver observer : observers) {
            try {
                observer.onEvent(event);
            } catch (RuntimeException ex) {
                System.err.println("[OBSERVER ISOLATED ERROR] "
                        + observer.getClass().getSimpleName() + ": " + ex.getMessage());
            }
        }
    }
}
