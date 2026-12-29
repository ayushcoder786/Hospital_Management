package com.hospital.policy;

import com.hospital.contract.Contracts;
import com.hospital.contract.RoleContract;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.value.TimeSlot;

/**
 * Polymorphic scheduling rule contract (CO2 P04 / CO3 OCP).
 *
 * <p><b>Behavioural Contract:</b>
 * <ul>
 *   <li><b>@pre</b> doctor != null && slot != null</li>
 *   <li><b>@post</b> returns non-null {@link RuleEvaluation} with non-blank reason</li>
 * </ul>
 */
@RoleContract(actor = "Clinic Scheduling")
@FunctionalInterface
public interface SchedulingRule {

    RuleEvaluation evaluate(Doctor doctor, TimeSlot slot);

    final class RuleEvaluation {
        private final boolean allowed;
        private final String reason;

        private RuleEvaluation(boolean allowed, String reason) {
            this.allowed = allowed;
            this.reason = reason;
        }

        public static RuleEvaluation allow() {
            return new RuleEvaluation(true, "OK");
        }

        public static RuleEvaluation reject(String reason) {
            Contracts.requireNonBlank(reason, "rejectionReason");
            return new RuleEvaluation(false, reason.trim());
        }

        public boolean isAllowed() {
            return allowed;
        }

        public String getReason() {
            return reason;
        }
    }
}
