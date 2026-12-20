package com.vinu.devices.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

/** Returns errors as problem details. The parent class covers Spring's own errors, such as malformed JSON. */
@RestControllerAdvice
public class DeviceExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(DeviceExceptionHandler.class);

    /** Returns 404 for an unknown device ID. */
    @ExceptionHandler
    ProblemDetail handleNotFound(DeviceNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    /** Returns 409 for a change that is not allowed while the device is in use. */
    @ExceptionHandler
    ProblemDetail handleInUse(DeviceInUseException exception, HttpServletRequest request) {
        log.warn("Rejected {} {}: {}", request.getMethod(), request.getRequestURI(), exception.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    /** Returns 409 if another request changed or deleted the device after this one had read it. */
    @ExceptionHandler
    ProblemDetail handleConcurrentChange(OptimisticLockingFailureException exception, HttpServletRequest request) {
        log.warn("Rejected {} {}: changed by another request", request.getMethod(), request.getRequestURI());
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "The device was changed by another request. Fetch it again and retry.");
    }

    /** Returns a general 500 for everything else. The details are only logged, so clients never see them. */
    @ExceptionHandler
    ProblemDetail handleUnexpected(Exception exception, HttpServletRequest request) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), exception);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again later.");
    }

    /** Returns 400 for a body that cannot be read, and names the field if only one value is wrong. */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String detail = "The request body is missing or is not valid JSON";
        if (exception.getCause() instanceof MismatchedInputException cause && !cause.getPath().isEmpty()) {
            String field = cause.getPath().getLast().getPropertyName();
            detail = (cause instanceof UnrecognizedPropertyException ? "Unknown field: " : "Invalid value for field: ")
                    + field;
        }
        return handleExceptionInternal(
                exception, ProblemDetail.forStatusAndDetail(status, detail), headers, status, request);
    }

    /** Returns 400 and lists every invalid field, so clients can fix them all at once. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new TreeMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            errors.merge(error.getField(), error.getDefaultMessage(), (first, second) -> first + "; " + second);
        }

        ProblemDetail body = exception.getBody();
        body.setDetail("The request has invalid fields");
        body.setProperty("errors", errors);
        return handleExceptionInternal(exception, body, headers, status, request);
    }

    /** Returns 400 and lists every invalid query parameter, such as a negative page number. */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new TreeMap<>();
        for (ParameterValidationResult result : exception.getParameterValidationResults()) {
            for (MessageSourceResolvable error : result.getResolvableErrors()) {
                errors.merge(result.getMethodParameter().getParameterName(), error.getDefaultMessage(),
                        (first, second) -> first + "; " + second);
            }
        }

        ProblemDetail body = exception.getBody();
        body.setDetail("The request has invalid parameters");
        body.setProperty("errors", errors);
        return handleExceptionInternal(exception, body, headers, status, request);
    }
}
