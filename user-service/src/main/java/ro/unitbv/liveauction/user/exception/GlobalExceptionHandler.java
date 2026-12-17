package ro.unitbv.liveauction.user.exception;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import ro.unitbv.liveauction.user.controller.UserHeaders;

/**
 * Every error of user-service as RFC 9457 ProblemDetail with the extra property {@code code}
 * (docs/api-contracts.md §3). Spring MVC's own exceptions (bad JSON, unknown route, wrong method...) go through
 * {@link ResponseEntityExceptionHandler} and get a {@code code} derived from their status.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String INVALID_FIELDS = "Cererea conține câmpuri invalide.";

    @ExceptionHandler(ApiException.class)
    ResponseEntity<Object> handleApi(ApiException ex) {
        return problem(ex.getCode(), ex.getMessage());
    }

    /** A concurrent request inserted the same username or email between our check and our insert. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Object> handleDataIntegrity(DataIntegrityViolationException ex) {
        String message = String.valueOf(ex.getMostSpecificCause().getMessage()).toLowerCase();
        if (message.contains("uq_user_profiles_email")) {
            return problem(ErrorCode.EMAIL_TAKEN, "Emailul este deja folosit.");
        }
        if (message.contains("users.primary") || message.contains("pk_users")) {
            return problem(ErrorCode.USERNAME_TAKEN, "Username-ul este deja folosit.");
        }
        log.error("Unexpected data integrity violation", ex);
        return problem(ErrorCode.INTERNAL_ERROR, "A apărut o eroare neprevăzută.");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return problem(ErrorCode.INTERNAL_ERROR, "A apărut o eroare neprevăzută.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(GlobalExceptionHandler::fieldError)
                .toList();
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, INVALID_FIELDS);
        body.setProperty("code", ErrorCode.VALIDATION_FAILED.name());
        body.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(body);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> errors = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> Map.of(
                                "field", String.valueOf(result.getMethodParameter().getParameterName()),
                                "message", String.valueOf(error.getDefaultMessage()))))
                .toList();
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, INVALID_FIELDS);
        body.setProperty("code", ErrorCode.VALIDATION_FAILED.name());
        body.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(body);
    }

    /** No {@code X-User-Name}: the request did not come through the gateway with a valid token. */
    @Override
    protected ResponseEntity<Object> handleServletRequestBindingException(ServletRequestBindingException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (ex instanceof MissingRequestHeaderException missing
                && UserHeaders.USER_NAME.equalsIgnoreCase(missing.getHeaderName())) {
            return problem(ErrorCode.UNAUTHORIZED, "Autentificarea este necesară.");
        }
        return super.handleServletRequestBindingException(ex, headers, status, request);
    }

    /** Adds {@code code} to the ProblemDetail of the exceptions handled by Spring MVC itself. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail problem
                && (problem.getProperties() == null || !problem.getProperties().containsKey("code"))) {
            problem.setProperty("code", codeFor(statusCode));
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }

    private static String codeFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> ErrorCode.VALIDATION_FAILED.name();
            case 401 -> ErrorCode.UNAUTHORIZED.name();
            case 403 -> ErrorCode.FORBIDDEN.name();
            case 404 -> ErrorCode.NOT_FOUND.name();
            default -> {
                HttpStatus known = HttpStatus.resolve(status.value());
                if (status.is5xxServerError() || known == null) {
                    yield ErrorCode.INTERNAL_ERROR.name();
                }
                yield known.name();
            }
        };
    }

    private static Map<String, String> fieldError(FieldError error) {
        return Map.of("field", error.getField(), "message", String.valueOf(error.getDefaultMessage()));
    }

    private static ResponseEntity<Object> problem(ErrorCode code, String detail) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(code.status(), detail);
        body.setProperty("code", code.name());
        return ResponseEntity.status(code.status()).body(body);
    }
}
