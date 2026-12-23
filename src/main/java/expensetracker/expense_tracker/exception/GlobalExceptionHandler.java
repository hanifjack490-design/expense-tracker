package expensetracker.expense_tracker.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.security.authentication.BadCredentialsException;

import java.time.Instant;
import java.util.Comparator;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.TreeMap;

/**
 * Catches exceptions thrown in controllers and services and turns them
 * into clean, safe JSON error responses.
 *
 * Why extend ResponseEntityExceptionHandler?
 * It already handles the standard Spring MVC exceptions with the right
 * status codes and headers (for example 405 with its Allow header).
 * Every response here is finally sent through the parent's
 * handleExceptionInternal(), so Spring's own behavior is kept:
 * its response headers, and its handling of responses that are
 * already committed (partly sent to the client).
 *
 * Safety rules followed in this class:
 * - Every message sent to the client is written here, in this file.
 *   Raw exception messages and Spring's error details are never sent,
 *   because they can contain submitted values, SQL or internal details.
 * - Rejected values are never read, sent or logged.
 * - Logs contain only the exception class and where it was thrown,
 *   never the exception message, request body or stack trace.
 *
 * ---------------------------------------------------------------
 * About HTTP 409 (Conflict) and IllegalStateException
 * ---------------------------------------------------------------
 * IllegalStateException is a very general Java exception. Libraries and
 * your own bugs can throw it too, so it is NOT mapped to 409 here.
 * Right now it falls through to the catch-all handler and returns 500.
 *
 * Service changes needed later, to get 409 for real conflicts:
 *   1. Create a small exception in this package, for example
 *      BusinessConflictException extends RuntimeException.
 *   2. In your services, throw it for known conflicts (such as an email
 *      that is already registered) instead of IllegalStateException.
 *   3. Add a handler in this class, like this:
 *
 *      @ExceptionHandler(BusinessConflictException.class)
 *      public ResponseEntity<Object> handleConflict(
 *              BusinessConflictException ex, WebRequest request) {
 *          return buildResponse(ex, HttpStatus.CONFLICT, new HttpHeaders(),
 *                  request, "The request conflicts with existing data.", null);
 *      }
 *
 * The same idea works for other cases: a dedicated exception type lets
 * you choose a precise status and a safe message.
 */
// @RestControllerAdvice applies this class to all controllers and
// writes the returned objects as JSON.
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // One fixed text for all server-side failures.
    private static final String SERVER_ERROR_MESSAGE =
            "An unexpected error occurred. Please try again later.";

    /**
     * The JSON structure sent for every error.
     * A record is a short way to write a class that only holds data.
     *
     * fieldErrors is only filled for validation errors. It maps a field name
     * to its message, for example {"email": "Email is required"}.
     * @JsonInclude leaves it out of the JSON when it is null or empty.
     */
    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public record ApiError(
            Instant timestamp,
            int status,
            String error,
            String message,
            Map<String, String> fieldErrors) {
    }

    // ---------------------------------------------------------------
    // Exceptions thrown by your own code
    // ---------------------------------------------------------------

    // @ExceptionHandler says which exception type a method handles.
    // The message is fixed text. The exception's own message is ignored.
    @ExceptionHandler(BusinessConflictException.class)
    public ResponseEntity<Object> handleBusinessConflict(
        BusinessConflictException ex, WebRequest request) {

        return buildResponse(
            ex,
            HttpStatus.CONFLICT,
            new HttpHeaders(),
            request,
            "The request conflicts with existing data.",
            null
    );
}
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> handleIllegalArgument(
            IllegalArgumentException ex, WebRequest request) {
        return buildResponse(ex, HttpStatus.BAD_REQUEST, new HttpHeaders(), request,
                "The request contains an invalid value.", null);
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Object> handleNoSuchElement(
            NoSuchElementException ex, WebRequest request) {
        return buildResponse(ex, HttpStatus.NOT_FOUND, new HttpHeaders(), request,
                "The requested resource was not found.", null);
    }

    // Catch-all: Spring always picks the most specific handler, so this runs
    // only when nothing else matches (including IllegalStateException).
    @ExceptionHandler(BadCredentialsException.class)
public ResponseEntity<Object> handleBadCredentials(
        BadCredentialsException ex, WebRequest request) {

    return buildResponse(
            ex,
            HttpStatus.UNAUTHORIZED,
            new HttpHeaders(),
            request,
            "Invalid email or password.",
            null
    );
}
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        return buildResponse(ex, HttpStatus.INTERNAL_SERVER_ERROR, new HttpHeaders(),
                request, SERVER_ERROR_MESSAGE, null);
    }

    // ---------------------------------------------------------------
    // Spring MVC exceptions: overriding the ready-made handlers
    // ---------------------------------------------------------------

    // Thrown when @Valid fails on a @RequestBody object.
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {

        // A TreeMap keeps the fields sorted, so the output is predictable.
        Map<String, String> fieldErrors = new TreeMap<>();

        // Sort the errors first, so combined messages also come out in a
        // predictable order. Only the field name and the message are used.
        // getRejectedValue() is deliberately never called, so submitted
        // values (such as passwords) can never leak.
        ex.getBindingResult().getFieldErrors().stream()
                .sorted(Comparator.comparing(FieldError::getField)
                        .thenComparing(error -> String.valueOf(error.getDefaultMessage())))
                .forEach(error -> {
                    String text = (error.getDefaultMessage() == null)
                            ? "Invalid value"
                            : error.getDefaultMessage();

                    // One field can fail several rules at once (for example
                    // @NotBlank and @Size). merge() joins the messages
                    // instead of letting one replace the other, and skips
                    // exact duplicates.
                    fieldErrors.merge(error.getField(), text,
                            (existing, added) -> existing.equals(added)
                                    ? existing
                                    : existing + "; " + added);
                });

        return buildResponse(ex, HttpStatus.BAD_REQUEST, headers, request,
                "Validation failed. See fieldErrors for details.", fieldErrors);
    }

    // Thrown when the JSON body is malformed or has the wrong data types.
    // Jackson's own message can contain parts of the submitted data,
    // so a fixed message is used.
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        return buildResponse(ex, HttpStatus.BAD_REQUEST, headers, request,
                "Malformed JSON request or invalid field format.", null);
    }

    // Thrown when a value cannot be converted to the needed type,
    // for example /api/categories/abc where a number is expected.
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {

        // The parameter name comes from your own code, so it is safe to show.
        // The value that was sent is never included.
        String message = (ex instanceof MethodArgumentTypeMismatchException mismatch)
                ? "Invalid value for parameter '" + mismatch.getName() + "'."
                : "A request parameter has an invalid type.";

        return buildResponse(ex, HttpStatus.BAD_REQUEST, headers, request, message, null);
    }

    // Every other Spring MVC exception ends up here with its correct status
    // (405, 415, 404 for unknown URLs and so on) and its own headers.
    // Spring's detailed error text is ignored. A fixed message per status is used.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        return buildResponse(ex, statusCode, headers, request, messageFor(statusCode), null);
    }

    // ---------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------

    // Builds every response in one place, so the handlers above stay short.
    private ResponseEntity<Object> buildResponse(
            Exception ex, HttpStatusCode status, HttpHeaders headers,
            WebRequest request, String message, Map<String, String> fieldErrors) {

        if (status.is5xxServerError()) {
            logServerError(ex);
        }

        HttpStatus resolved = HttpStatus.resolve(status.value());
        String reason = (resolved != null) ? resolved.getReasonPhrase() : "Error";

        ApiError body = new ApiError(Instant.now(), status.value(), reason, message, fieldErrors);

        // The parent method keeps Spring's behavior: it sends our headers
        // (such as Allow for 405), and it safely ignores the response if
        // it has already been committed.
        return super.handleExceptionInternal(ex, body, headers, status, request);
    }

    // Fixed, safe text for each status code.
    private String messageFor(HttpStatusCode status) {
        if (status.is5xxServerError()) {
            return SERVER_ERROR_MESSAGE;
        }
        return switch (status.value()) {
            case 400 -> "The request is invalid.";
            case 404 -> "The requested resource was not found.";
            case 405 -> "The HTTP method is not supported for this endpoint.";
            case 406 -> "The requested response format is not supported.";
            case 415 -> "The request content type is not supported.";
            default -> "The request could not be processed.";
        };
    }

    // Logs only the class name and the place where the problem started.
    // The exception message and stack trace are left out on purpose,
    // because they can contain SQL, submitted values or other sensitive data.
    private void logServerError(Exception ex) {
        Throwable root = ex;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        StackTraceElement[] trace = root.getStackTrace();
        String origin = (trace.length > 0) ? trace[0].toString() : "unknown location";

        log.error("Server error: {} at {}", root.getClass().getName(), origin);
    }
}