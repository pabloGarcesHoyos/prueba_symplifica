package com.symplifica.dashboard.benefit.exception;

/**
 * Thrown when a {@code PUT /api/beneficios/{id}} request carries an
 * {@code employeeId} that does not match the benefit's actual owner.
 * Reassigning a benefit to a different employee via this endpoint is not
 * supported — this is deliberate, not an oversight, hence a dedicated
 * exception (mapped to {@code 409 Conflict}) instead of silently ignoring the
 * mismatched field.
 */
public class BenefitEmployeeMismatchException extends RuntimeException {

    public BenefitEmployeeMismatchException(Long benefitId, Long actualEmployeeId, Long requestedEmployeeId) {
        super("El beneficio " + benefitId + " pertenece al empleado " + actualEmployeeId + ", no a "
                + requestedEmployeeId + ". Reasignar beneficios entre empleados no está soportado.");
    }
}
