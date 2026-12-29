package com.hospital.facade;

import com.hospital.contract.Contracts;
import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.AppointmentType;
import com.hospital.domain.entity.ConsultationBill;
import com.hospital.domain.entity.Department;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.value.AppointmentId;
import com.hospital.domain.value.DoctorId;
import com.hospital.domain.value.PatientId;
import com.hospital.domain.value.TimeSlot;
import com.hospital.policy.FeeCalculationPolicy;
import com.hospital.policy.SlotAllocator;
import com.hospital.port.AppointmentRepository;
import com.hospital.port.DepartmentRepository;
import com.hospital.port.DoctorRepository;
import com.hospital.port.PatientRepository;
import com.hospital.service.AppointmentBookingService;
import com.hospital.service.BillingService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Facade Pattern: Unified entry point coordinating registration, scheduling, booking,
 * billing (with rollback on payment failure), completion, and cancellation.
 */
public class HospitalAppointmentFacade {

    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentBookingService bookingService;
    private final BillingService billingService;

    public HospitalAppointmentFacade(
            DepartmentRepository departmentRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            AppointmentRepository appointmentRepository,
            AppointmentBookingService bookingService,
            BillingService billingService) {
        this.departmentRepository = Contracts.requireNonNull(departmentRepository, "departmentRepository");
        this.doctorRepository = Contracts.requireNonNull(doctorRepository, "doctorRepository");
        this.patientRepository = Contracts.requireNonNull(patientRepository, "patientRepository");
        this.appointmentRepository = Contracts.requireNonNull(appointmentRepository, "appointmentRepository");
        this.bookingService = Contracts.requireNonNull(bookingService, "bookingService");
        this.billingService = Contracts.requireNonNull(billingService, "billingService");
    }

    public List<Department> listDepartments() {
        return departmentRepository.findAll();
    }

    public List<Doctor> listDoctors() {
        return doctorRepository.findAll();
    }

    public List<Patient> listPatients() {
        return patientRepository.findAll();
    }

    public List<Appointment> listAppointments() {
        return appointmentRepository.findAll();
    }

    public Optional<TimeSlot> findAvailableSlot(
            DoctorId doctorId,
            LocalDate date,
            int durationMinutes,
            LocalTime windowStart,
            LocalTime windowEnd,
            SlotAllocator allocator) {
        Contracts.requireNonNull(allocator, "slotAllocator");
        Doctor doctor = doctorRepository.findById(Contracts.requireNonNull(doctorId, "doctorId"))
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found: " + doctorId));
        return allocator.findAvailableSlot(doctor, date, durationMinutes, windowStart, windowEnd);
    }

    public void registerDepartment(Department department) {
        departmentRepository.save(Contracts.requireNonNull(department, "department"));
    }

    public void registerDoctor(Doctor doctor) {
        Contracts.requireNonNull(doctor, "doctor");
        departmentRepository.findById(doctor.getDepartmentId()).ifPresent(dept -> {
            dept.assignDoctor(doctor.getId());
            departmentRepository.save(dept);
        });
        doctorRepository.save(doctor);
    }

    public void registerPatient(Patient patient) {
        patientRepository.save(Contracts.requireNonNull(patient, "patient"));
    }

    public BookingConfirmation bookAndBillAppointment(
            PatientId patientId,
            DoctorId doctorId,
            AppointmentType type,
            LocalDate date,
            LocalTime startTime,
            String reasonForVisit,
            FeeCalculationPolicy feePolicy,
            String paymentToken) {
        Appointment appointment = bookingService.bookAppointment(
                patientId, doctorId, type, date, startTime, reasonForVisit);
        Patient patient = patientRepository.findById(patientId).orElseThrow();
        Doctor doctor = doctorRepository.findById(doctorId).orElseThrow();

        try {
            ConsultationBill bill = billingService.generateAndPayBill(
                    appointment, patient, doctor, feePolicy, paymentToken);
            return new BookingConfirmation(appointment, bill);
        } catch (RuntimeException ex) {
            bookingService.cancelAppointment(appointment.getId(), "Payment rollback: " + ex.getMessage());
            throw ex;
        }
    }

    public Appointment rescheduleAppointment(AppointmentId appointmentId, TimeSlot newSlot) {
        return bookingService.rescheduleAppointment(appointmentId, newSlot);
    }

    public void completeAppointment(AppointmentId appointmentId, String clinicalNotes) {
        bookingService.completeAppointment(appointmentId, clinicalNotes);
    }

    public void cancelAppointment(AppointmentId appointmentId, String reason) {
        bookingService.cancelAppointment(appointmentId, reason);
    }

    public record BookingConfirmation(Appointment appointment, ConsultationBill bill) {
    }
}
