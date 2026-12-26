package ro.unitbv.liveauction.auction.exception;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Every error of auction-service, from all modules, as RFC 9457 ProblemDetail with the extra property {@code code}
 * (docs/api-contracts.md §3). {@link ApiException} and Spring MVC's own exceptions (bad JSON, unknown route, wrong
 * method...) go through {@link ResponseEntityExceptionHandler}; the latter get a {@code code} derived from their status.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String USER_NAME_HEADER = "X-User-Name";

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return problem(ErrorCode.INTERNAL_ERROR, "A apărut o eroare neprevăzută.");
    }

    /** A {@code sort} parameter that names a property which does not exist. */
    @ExceptionHandler(PropertyReferenceException.class)
    ResponseEntity<Object> handleUnknownSortProperty(PropertyReferenceException ex) {
        return invalidFields(List.of(Map.of("field", "sort", "message", "câmp necunoscut")));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return invalidFields(ex.getBindingResult().getFieldErrors().stream()
                .map(error -> Map.of("field", error.getField(),
                        "message", String.valueOf(error.getDefaultMessage())))
                .toList());
    }

    /** Constraints written directly on controller parameters. */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return invalidFields(ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> Map.of(
                                "field", String.valueOf(result.getMethodParameter().getParameterName()),
                                "message", String.valueOf(error.getDefaultMessage()))))
                .toList());
    }

    /** No {@code X-User-Name}: the request did not come through the gateway with a valid token. */
    @Override
    protected ResponseEntity<Object> handleServletRequestBindingException(ServletRequestBindingException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (ex instanceof MissingRequestHeaderException missing
                && USER_NAME_HEADER.equalsIgnoreCase(missing.getHeaderName())) {
            return problem(ErrorCode.UNAUTHORIZED, "Autentificarea este necesară.");
        }
        return super.handleServletRequestBindingException(ex, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return problem(ErrorCode.PHOTO_TOO_LARGE, "Fișierul depășește dimensiunea maximă permisă.");
    }

    /** Adds {@code code} to the ProblemDetail of the exceptions handled by Spring MVC itself. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode statusCode, WebRequest request) {
        // Some exceptions arrive without a body and get one only inside super, so work on its result.
        ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, statusCode, request);
        if (response != null && response.getBody() instanceof ProblemDetail problem
                && (problem.getProperties() == null || !problem.getProperties().containsKey("code"))) {
            problem.setProperty("code", codeFor(statusCode));
        }
        return response;
    }

    private static String codeFor(HttpStatusCode status) {
        if (status.value() == 404) {
            return ErrorCode.NOT_FOUND.name();
        }
        HttpStatus known = HttpStatus.resolve(status.value());
        if (status.is5xxServerError() || known == null) {
            return ErrorCode.INTERNAL_ERROR.name();
        }
        return status.value() == 400 ? ErrorCode.VALIDATION_FAILED.name() : known.name();
    }

    private static ResponseEntity<Object> invalidFields(List<Map<String, String>> errors) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Cererea conține câmpuri invalide.");
        body.setProperty("code", ErrorCode.VALIDATION_FAILED.name());
        body.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(body);
    }

    private static ResponseEntity<Object> problem(ErrorCode code, String detail) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(code.status(), detail);
        body.setProperty("code", code.name());
        return ResponseEntity.status(code.status()).body(body);
    }
}
