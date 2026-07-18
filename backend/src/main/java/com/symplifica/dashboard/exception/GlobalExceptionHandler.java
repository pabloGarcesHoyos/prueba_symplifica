package com.symplifica.dashboard.exception;

import com.symplifica.dashboard.auth.exception.InvalidCredentialsException;
import com.symplifica.dashboard.auth.exception.InvalidPasswordChangeException;
import com.symplifica.dashboard.auth.exception.UserDeletionNotAllowedException;
import com.symplifica.dashboard.auth.exception.UserNotFoundException;
import com.symplifica.dashboard.auth.exception.UsernameAlreadyExistsException;
import com.symplifica.dashboard.benefit.exception.BenefitEmployeeMismatchException;
import com.symplifica.dashboard.benefit.exception.BenefitNotFoundException;
import com.symplifica.dashboard.employee.exception.EmployeeNotFoundException;
import com.symplifica.dashboard.geolocation.exception.GeolocationServiceException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Centralized translation of domain exceptions into HTTP responses, shared by
 * the {@code employee}, {@code benefit} and {@code auth} controllers.
 * <p>
 * Division of responsibility for auth-related {@code 401}s: this class
 * handles {@link InvalidCredentialsException}, which is a normal application
 * exception thrown by {@code AuthServiceImpl} from inside a controller method
 * on the (public) {@code /api/auth/login} endpoint — it never touches Spring
 * Security's filter chain. {@code RestAuthenticationEntryPoint} and {@code
 * RestAccessDeniedHandler} (in the {@code auth} package) handle the other
 * kind of {@code 401}/{@code 403}: a request that Spring Security itself
 * rejects — missing/invalid JWT, insufficient role — before it ever reaches a
 * controller. Two different layers, two different mechanisms; folding the
 * security-layer cases into this {@code @RestControllerAdvice} isn't
 * possible, since {@code @ExceptionHandler} only sees exceptions thrown by
 * controller code.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String GENERIC_ERROR_MESSAGE = "Ha ocurrido un error interno";

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCredentials(InvalidCredentialsException ex) {
        log.warn("Failed login attempt");
        ErrorResponse body = new ErrorResponse(HttpStatus.UNAUTHORIZED.value(), ex.getMessage(), Instant.now());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    @ExceptionHandler(EmployeeNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleEmployeeNotFound(EmployeeNotFoundException ex) {
        return notFound(ex.getMessage());
    }

    @ExceptionHandler(BenefitNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleBenefitNotFound(BenefitNotFoundException ex) {
        return notFound(ex.getMessage());
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFound(UserNotFoundException ex) {
        return notFound(ex.getMessage());
    }

    @ExceptionHandler(BenefitEmployeeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleBenefitEmployeeMismatch(BenefitEmployeeMismatchException ex) {
        log.warn("Benefit/employee mismatch on update: {}", ex.getMessage());
        ErrorResponse body = new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage(), Instant.now());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(UsernameAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleUsernameAlreadyExists(UsernameAlreadyExistsException ex) {
        log.warn("Username conflict: {}", ex.getMessage());
        ErrorResponse body = new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage(), Instant.now());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(UserDeletionNotAllowedException.class)
    public ResponseEntity<ErrorResponse> handleUserDeletionNotAllowed(UserDeletionNotAllowedException ex) {
        log.warn("User deletion rejected: {}", ex.getMessage());
        ErrorResponse body = new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage(), Instant.now());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    /**
     * {@code 400}, not {@code 401} — see {@link InvalidPasswordChangeException}'s
     * Javadoc for why: this is a business-rule failure on a request from an
     * already-authenticated user, not a failure to authenticate the session.
     */
    @ExceptionHandler(InvalidPasswordChangeException.class)
    public ResponseEntity<ErrorResponse> handleInvalidPasswordChange(InvalidPasswordChangeException ex) {
        log.warn("Rejected password change: {}", ex.getMessage());
        ErrorResponse body = new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage(), Instant.now());
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        ValidationErrorResponse body = new ValidationErrorResponse(
                HttpStatus.BAD_REQUEST.value(), "Validation failed", fieldErrors, Instant.now());
        return ResponseEntity.badRequest().body(body);
    }

    /**
     * Kept as a safety net even though {@code BenefitServiceImpl} already
     * catches this exception on its main flow (see {@code resolveCoordinates}):
     * any other future caller of {@code GeolocationClient} that lets it
     * propagate still gets a sensible HTTP response instead of a 500.
     */
    @ExceptionHandler(GeolocationServiceException.class)
    public ResponseEntity<ErrorResponse> handleGeolocationServiceException(GeolocationServiceException ex) {
        log.warn("Geolocation error: {}", ex.getMessage());
        ErrorResponse body = new ErrorResponse(
                HttpStatus.SERVICE_UNAVAILABLE.value(), ex.getMessage(), Instant.now());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
    }

    /**
     * A path variable that doesn't parse as the declared type (e.g.
     * {@code GET /api/empleados/abc}, where {@code id} is a {@code Long}) is a
     * client input error, not a server bug. Without this handler it would fall
     * through to {@link #handleUnexpectedException}, turning a routine {@code 400}
     * into a misleading {@code 500} — Spring's own default behavior for this
     * exception is a {@code 400}, and adding a catch-all {@code Exception}
     * handler below would otherwise silently override that default.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String message = "Parámetro inválido: '" + ex.getName() + "'";
        log.warn("{}: {}", message, ex.getMessage());
        return ResponseEntity.badRequest().body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), message, Instant.now()));
    }

    /**
     * A malformed/unparseable JSON request body is also a client input error,
     * not a server bug — same reasoning as {@link #handleTypeMismatch}: Spring
     * would otherwise return {@code 400} for this by default, and the catch-all
     * {@code Exception} handler below would silently turn it into a {@code 500}.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException ex) {
        String message = "El cuerpo de la petición no es JSON válido";
        log.warn(message);
        return ResponseEntity.badRequest().body(new ErrorResponse(HttpStatus.BAD_REQUEST.value(), message, Instant.now()));
    }

    /**
     * Last-resort handler for anything not covered above (a bug, a driver-level
     * exception, an assertion failure, etc.). The full exception — including
     * the stack trace — is logged server-side with {@code log.error} for
     * diagnosis, but the HTTP client only ever receives a generic message:
     * exposing {@code ex.getMessage()} or the stack trace here could leak
     * internal details (SQL, class names, file paths) to an untrusted caller.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedException(Exception ex) {
        log.error("Unhandled exception", ex);
        ErrorResponse body = new ErrorResponse(
                HttpStatus.INTERNAL_SERVER_ERROR.value(), GENERIC_ERROR_MESSAGE, Instant.now());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }

    private ResponseEntity<ErrorResponse> notFound(String message) {
        log.warn("Resource not found: {}", message);
        ErrorResponse body = new ErrorResponse(HttpStatus.NOT_FOUND.value(), message, Instant.now());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    public record ErrorResponse(int status, String message, Instant timestamp) {
    }

    public record ValidationErrorResponse(int status, String message, Map<String, String> errors, Instant timestamp) {
    }
}
