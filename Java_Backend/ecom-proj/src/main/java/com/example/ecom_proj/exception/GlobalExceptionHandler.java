package com.example.ecom_proj.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Turns every failure into an RFC 7807 problem with a stable {@code code}. */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> handleApi(ApiException e, WebRequest request) {
        ProblemDetail problem = problem(statusOf(e.code().category()), e.code().name(), e.getMessage());
        e.details().forEach(problem::setProperty);
        return handleExceptionInternal(e, problem, new HttpHeaders(), HttpStatusCode.valueOf(problem.getStatus()), request);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<Object> handleStale(OptimisticLockingFailureException e, WebRequest request) {
        return respond(e, HttpStatus.CONFLICT, "VERSION_CONFLICT",
                "Somebody changed this in the meantime; reload it", request);
    }

    /** Lock timeout, deadlock victim or statement timeout: nothing was changed, so a retry is safe. */
    @ExceptionHandler({PessimisticLockingFailureException.class, QueryTimeoutException.class})
    public ResponseEntity<Object> handleBusy(Exception e, WebRequest request) {
        log.warn("Database contention: {}", e.getMessage());
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, "2");
        return handleExceptionInternal(e, problem(HttpStatus.SERVICE_UNAVAILABLE, "BUSY", "Please try again shortly"),
                headers, HttpStatus.SERVICE_UNAVAILABLE, request);
    }

    /** Mostly two requests racing for the same unique value. The constraint name goes to the log only. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleIntegrity(DataIntegrityViolationException e, WebRequest request) {
        log.warn("Constraint violation: {}", e.getMostSpecificCause().getMessage());
        return respond(e, HttpStatus.CONFLICT, "DUPLICATE_RESOURCE", "This conflicts with existing data", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception e, WebRequest request) {
        log.error("Unhandled exception", e);
        return respond(e, HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Something went wrong", request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        List<Map<String, String>> errors = Stream.concat(
                e.getFieldErrors().stream().map(error -> error(error.getField(), error)),
                e.getGlobalErrors().stream().map(error -> Map.of("field", error.getObjectName(),
                        "message", String.valueOf(error.getDefaultMessage())))).toList();
        return invalid(e, errors, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException e,
                                                                            HttpHeaders headers, HttpStatusCode status,
                                                                            WebRequest request) {
        List<Map<String, String>> errors = e.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream().map(error -> Map.of(
                        "field", String.valueOf(result.getMethodParameter().getParameterName()),
                        "message", String.valueOf(error.getDefaultMessage()))))
                .toList();
        return invalid(e, errors, headers, status, request);
    }

    /** Adds a code to the problems Spring MVC creates itself. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        Object problem = body == null && e instanceof ErrorResponse response ? response.getBody() : body;
        if (problem instanceof ProblemDetail detail) {
            if (detail.getProperties() == null || !detail.getProperties().containsKey("code")) {
                detail.setProperty("code", status.is4xxClientError() ? "REQUEST_INVALID" : "INTERNAL_ERROR");
            }
        }
        return super.handleExceptionInternal(e, problem, headers, status, request);
    }

    private ResponseEntity<Object> invalid(Exception e, List<Map<String, String>> errors, HttpHeaders headers,
                                           HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "REQUEST_INVALID", "Some fields are not valid");
        problem.setProperty("errors", errors);
        return handleExceptionInternal(e, problem, headers, status, request);
    }

    private ResponseEntity<Object> respond(Exception e, HttpStatus status, String code, String detail,
                                           WebRequest request) {
        return handleExceptionInternal(e, problem(status, code, detail), new HttpHeaders(), status, request);
    }

    private static Map<String, String> error(String field, FieldError error) {
        return Map.of("field", field, "message", String.valueOf(error.getDefaultMessage()));
    }

    private static ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }

    private static HttpStatus statusOf(ErrorCode.Category category) {
        return switch (category) {
            case BAD_REQUEST -> HttpStatus.BAD_REQUEST;
            case UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case UNPROCESSABLE -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
    }
}
