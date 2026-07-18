package com.symplifica.dashboard.auth.exception;

/**
 * Thrown for both "username doesn't exist" and "password doesn't match" —
 * deliberately the same exception with the same fixed message in both cases.
 * Distinguishing them in the response would let an attacker enumerate valid
 * usernames one login attempt at a time.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Credenciales inválidas");
    }
}
