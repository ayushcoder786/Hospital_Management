package com.hospital.domain.entity;

import com.hospital.contract.Contracts;

import java.time.LocalDateTime;

/**
 * Sealed state hierarchy making illegal appointment states unrepresentable at the type level (CO1).
 *
 * <p>A {@code Requested} or {@code Confirmed} appointment cannot hold clinical notes or a
 * cancellation reason, while {@code Completed} and {@code Cancelled} guarantee those required
 * artifacts at construction time.
 */
public sealed interface AppointmentState permits
        AppointmentState.Requested,
        AppointmentState.Confirmed,
        AppointmentState.Completed,
        AppointmentState.Cancelled,
        AppointmentState.NoShow {

    record Requested() implements AppointmentState {
    }

    record Confirmed() implements AppointmentState {
    }

    record Completed(String clinicalNotes, LocalDateTime completedAt) implements AppointmentState {
        public Completed {
            Contracts.requireNonBlank(clinicalNotes, "clinicalNotes");
            Contracts.requireNonNull(completedAt, "completedAt");
            clinicalNotes = clinicalNotes.trim();
        }
    }

    record Cancelled(String cancellationReason, LocalDateTime cancelledAt) implements AppointmentState {
        public Cancelled {
            Contracts.requireNonBlank(cancellationReason, "cancellationReason");
            Contracts.requireNonNull(cancelledAt, "cancelledAt");
            cancellationReason = cancellationReason.trim();
        }
    }

    record NoShow(LocalDateTime markedAt) implements AppointmentState {
        public NoShow {
            Contracts.requireNonNull(markedAt, "markedAt");
        }
    }
}
