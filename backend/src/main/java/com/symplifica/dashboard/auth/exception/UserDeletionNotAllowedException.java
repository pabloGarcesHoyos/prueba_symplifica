package com.symplifica.dashboard.auth.exception;

/** Covers both safeguards on {@code DELETE /api/auth/usuarios/{id}}: self-deletion and deleting the last remaining user. */
public class UserDeletionNotAllowedException extends RuntimeException {

    private UserDeletionNotAllowedException(String message) {
        super(message);
    }

    public static UserDeletionNotAllowedException selfDeletion() {
        return new UserDeletionNotAllowedException("No puedes eliminar tu propio usuario.");
    }

    public static UserDeletionNotAllowedException lastRemainingUser() {
        return new UserDeletionNotAllowedException(
                "No se puede eliminar el último usuario del sistema.");
    }
}
