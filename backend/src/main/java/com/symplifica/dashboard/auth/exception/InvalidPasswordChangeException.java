package com.symplifica.dashboard.auth.exception;

/**
 * Covers every business-rule failure of a password change (as opposed to
 * Bean Validation failures like "too short", which never reach the service):
 * wrong current password, new/confirm mismatch, or reusing the current
 * password as the new one. All three map to {@code 400} — the request is
 * being made by an already-authenticated user, so an incorrect current
 * password here is a failed business validation of *this specific request*,
 * not a failure to authenticate the session itself (that's what login's
 * {@code 401} is for).
 */
public class InvalidPasswordChangeException extends RuntimeException {

    private InvalidPasswordChangeException(String message) {
        super(message);
    }

    public static InvalidPasswordChangeException incorrectCurrentPassword() {
        return new InvalidPasswordChangeException("La contraseña actual no es correcta.");
    }

    public static InvalidPasswordChangeException confirmationMismatch() {
        return new InvalidPasswordChangeException("La nueva contraseña y su confirmación no coinciden.");
    }

    public static InvalidPasswordChangeException sameAsCurrentPassword() {
        return new InvalidPasswordChangeException("La nueva contraseña no puede ser igual a la actual.");
    }
}
