package com.cosmocats.marketplace.web.exception;

import com.cosmocats.marketplace.application.exception.CategoryNotFoundException;
import com.cosmocats.marketplace.application.exception.ExchangeRateInvalidResponseException;
import com.cosmocats.marketplace.application.exception.ExchangeRateUnavailableException;
import com.cosmocats.marketplace.application.exception.ProductAlreadyExistsException;
import com.cosmocats.marketplace.application.exception.ProductNotFoundException;
import com.cosmocats.marketplace.application.exception.UnsupportedCurrencyException;
import com.cosmocats.marketplace.featuretoggle.FeatureNotAvailableException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;

/**
 * Turns every error into an RFC 9457 problem detail. Validation problems also carry an {@code errors} array.
 * Internal details of unexpected errors go only to the log, never to the client.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Comparator<FieldViolation> VIOLATION_ORDER =
            Comparator.comparing(FieldViolation::field).thenComparing(FieldViolation::message);

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldViolation> violations = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldViolation(error.getField(), messageOf(error)))
                .toList();
        return validationProblem(violations, pathOf(request));
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldViolation> violations = new ArrayList<>();
        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            if (result instanceof ParameterErrors errors) {
                errors.getFieldErrors().forEach(error -> violations.add(new FieldViolation(error.getField(), messageOf(error))));
            } else {
                String parameter = result.getMethodParameter().getParameterName();
                for (MessageSourceResolvable error : result.getResolvableErrors()) {
                    violations.add(new FieldViolation(parameter, error.getDefaultMessage()));
                }
            }
        }
        return validationProblem(violations, pathOf(request));
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String name = ex instanceof MethodArgumentTypeMismatchException mismatch ? mismatch.getName() : ex.getPropertyName();
        return validationProblem(List.of(new FieldViolation(name, "has an invalid value")), pathOf(request));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String detail = "Request body is not valid JSON";
        if (ex.getMostSpecificCause() instanceof JacksonException jackson && !jackson.getPath().isEmpty()) {
            String field = jackson.getPath().stream()
                    .map(reference -> reference.getPropertyName() != null
                            ? reference.getPropertyName() : "[" + reference.getIndex() + "]")
                    .collect(Collectors.joining("."));
            detail = "Field '%s' has a value of the wrong type".formatted(field);
        }
        ProblemDetail problem = ProblemFactory.problem(
                HttpStatus.BAD_REQUEST, "malformed-request", "Malformed request", detail, pathOf(request));
        return ResponseEntity.badRequest().body(problem);
    }

    @ExceptionHandler(ProductNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(ProductNotFoundException ex, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, "product-not-found", "Product not found", ex.getMessage(), request);
    }

    @ExceptionHandler(ProductAlreadyExistsException.class)
    public ResponseEntity<ProblemDetail> handleDuplicate(ProductAlreadyExistsException ex, HttpServletRequest request) {
        return respond(HttpStatus.CONFLICT, "product-already-exists", "Product already exists", ex.getMessage(), request);
    }

    @ExceptionHandler(CategoryNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleUnknownCategory(CategoryNotFoundException ex, HttpServletRequest request) {
        return respond(HttpStatus.UNPROCESSABLE_CONTENT, "category-not-found", "Unknown category", ex.getMessage(), request);
    }

    @ExceptionHandler(UnsupportedCurrencyException.class)
    public ResponseEntity<ProblemDetail> handleUnsupportedCurrency(UnsupportedCurrencyException ex, HttpServletRequest request) {
        return respond(HttpStatus.UNPROCESSABLE_CONTENT, "unsupported-currency", "Unsupported currency", ex.getMessage(), request);
    }

    @ExceptionHandler(ExchangeRateUnavailableException.class)
    public ResponseEntity<ProblemDetail> handleRatesUnavailable(ExchangeRateUnavailableException ex, HttpServletRequest request) {
        return respond(HttpStatus.SERVICE_UNAVAILABLE, "exchange-rate-unavailable", "Exchange rates unavailable",
                "Exchange rates are temporarily unavailable, try again later", request);
    }

    @ExceptionHandler(ExchangeRateInvalidResponseException.class)
    public ResponseEntity<ProblemDetail> handleBadRates(ExchangeRateInvalidResponseException ex, HttpServletRequest request) {
        return respond(HttpStatus.BAD_GATEWAY, "exchange-rate-invalid-response", "Invalid exchange rate response",
                "The exchange rate service sent an answer that cannot be used", request);
    }

    /** A disabled feature looks like a missing resource to the client. */
    @ExceptionHandler(FeatureNotAvailableException.class)
    public ResponseEntity<ProblemDetail> handleDisabledFeature(FeatureNotAvailableException ex, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, "feature-not-available", "Feature not available", ex.getMessage(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "internal", "Internal server error",
                "Something went wrong on our side", request);
    }

    private ResponseEntity<Object> validationProblem(List<FieldViolation> violations, String instance) {
        List<FieldViolation> sorted = violations.stream().sorted(VIOLATION_ORDER).toList();
        String detail = sorted.stream()
                .map(violation -> "Field '%s' %s.".formatted(violation.field(), violation.message()))
                .collect(Collectors.joining(" "));
        ProblemDetail problem = ProblemFactory.problem(
                HttpStatus.BAD_REQUEST, "validation", "Validation failed", detail, instance);
        problem.setProperty("errors", sorted);
        return ResponseEntity.badRequest().body(problem);
    }

    private static ResponseEntity<ProblemDetail> respond(
            HttpStatus status, String type, String title, String detail, HttpServletRequest request) {
        return ResponseEntity.status(status)
                .body(ProblemFactory.problem(status, type, title, detail, request.getRequestURI()));
    }

    private static String messageOf(FieldError error) {
        return error.isBindingFailure() ? "has an invalid value" : error.getDefaultMessage();
    }

    private static String pathOf(WebRequest request) {
        return request instanceof ServletWebRequest servlet ? servlet.getRequest().getRequestURI() : null;
    }
}
