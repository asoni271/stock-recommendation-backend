package com.stockrecommendation.common.exception.handler;

import com.stockrecommendation.common.constant.ErrorCode;
import com.stockrecommendation.common.constant.ResponseMessages;
import com.stockrecommendation.common.exception.SRPException;
import com.stockrecommendation.common.response.Response;
import com.stockrecommendation.common.response.ErrorDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.ArrayList;
import java.util.List;

/**
 * Centralized exception handler translating domain and framework exceptions into uniform {@link Response} payloads.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(SRPException.class)
    public ResponseEntity<Response<Void>> handleSrpException(
            SRPException ex,
            HttpServletRequest request
    ) {
        ErrorCode errorCode = ex.getErrorCode();
        HttpStatus status = errorCode.getHttpStatus();
        if (status.is5xxServerError()) {
            log.error("Internal SRPException at [{}]: {}", request.getRequestURI(), ex.getMessage(), ex);
        } else {
            log.warn("Handled SRPException [{}] at [{}]: {}", errorCode.getCode(), request.getRequestURI(), ex.getMessage());
        }

        Response<Void> body = Response.error(
                status,
                errorCode.getCode(),
                ex.getMessage(),
                request.getRequestURI(),
                null,
                ex.getMetadata()
        );
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Response<Void>> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        List<ErrorDetails.ValidationError> validationErrors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::toValidationError)
                .toList();

        log.warn("Validation failed at [{}]: {} field error(s)", request.getRequestURI(), validationErrors.size());
        return buildErrorResponse(
                ErrorCode.VALIDATION_ERROR,
                ResponseMessages.VALIDATION_FAILED,
                request.getRequestURI(),
                validationErrors
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Response<Void>> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request
    ) {
        List<ErrorDetails.ValidationError> validationErrors = ex.getConstraintViolations()
                .stream()
                .map(this::toValidationError)
                .toList();

        log.warn("Constraint violation at [{}]: {} violation(s)", request.getRequestURI(), validationErrors.size());
        return buildErrorResponse(
                ErrorCode.VALIDATION_ERROR,
                ResponseMessages.VALIDATION_FAILED,
                request.getRequestURI(),
                validationErrors
        );
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Response<Void>> handleMethodValidation(
            HandlerMethodValidationException ex,
            HttpServletRequest request
    ) {
        List<ErrorDetails.ValidationError> validationErrors = new ArrayList<>();
        ex.getParameterValidationResults().forEach(result -> {
            String paramName = result.getMethodParameter().getParameterName();
            Object rejectedValue = result.getArgument();
            result.getResolvableErrors().forEach(err ->
                    validationErrors.add(ErrorDetails.ValidationError.builder()
                            .field(paramName)
                            .message(err.getDefaultMessage())
                            .rejectedValue(rejectedValue)
                            .build())
            );
        });

        log.warn("Method parameter validation failed at [{}]: {} error(s)", request.getRequestURI(), validationErrors.size());
        return buildErrorResponse(
                ErrorCode.VALIDATION_ERROR,
                ResponseMessages.VALIDATION_FAILED,
                request.getRequestURI(),
                validationErrors
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Response<Void>> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request
    ) {
        String expectedType = ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "valid type";
        String message = String.format(
                "Invalid value '%s' for parameter '%s'. Expected type: %s",
                ex.getValue(),
                ex.getName(),
                expectedType
        );
        log.warn("Type mismatch at [{}]: {}", request.getRequestURI(), message);
        return buildErrorResponse(ErrorCode.TYPE_MISMATCH, message, request.getRequestURI(), null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Response<Void>> handleMissingParameter(
            MissingServletRequestParameterException ex,
            HttpServletRequest request
    ) {
        String message = String.format("Required request parameter '%s' is missing", ex.getParameterName());
        log.warn("Missing parameter at [{}]: {}", request.getRequestURI(), message);
        return buildErrorResponse(ErrorCode.MISSING_PARAMETER, message, request.getRequestURI(), null);
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<Response<Void>> handlePropertyReference(
            PropertyReferenceException ex,
            HttpServletRequest request
    ) {
        String message = String.format("Invalid sort property '%s'", ex.getPropertyName());
        log.warn("Invalid sort property at [{}]: {}", request.getRequestURI(), message);
        return buildErrorResponse(ErrorCode.INVALID_ARGUMENT, message, request.getRequestURI(), null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Response<Void>> handleNoResourceFound(
            NoResourceFoundException ex,
            HttpServletRequest request
    ) {
        log.warn("Endpoint not found: [{}]", request.getRequestURI());
        return buildErrorResponse(
                ErrorCode.ENDPOINT_NOT_FOUND,
                ResponseMessages.ENDPOINT_NOT_FOUND,
                request.getRequestURI(),
                null
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Response<Void>> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request
    ) {
        String message = String.format("HTTP method '%s' is not supported for this endpoint", ex.getMethod());
        log.warn("Method not allowed at [{}]: {}", request.getRequestURI(), message);
        return buildErrorResponse(ErrorCode.METHOD_NOT_ALLOWED, message, request.getRequestURI(), null);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Response<Void>> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpServletRequest request
    ) {
        log.warn("Malformed request payload at [{}]: {}", request.getRequestURI(), ex.getMessage());
        return buildErrorResponse(
                ErrorCode.MALFORMED_REQUEST,
                ResponseMessages.MALFORMED_REQUEST,
                request.getRequestURI(),
                null
        );
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Response<Void>> handleAuthenticationException(
            AuthenticationException ex,
            HttpServletRequest request
    ) {
        ErrorCode errorCode = (ex instanceof DisabledException || ex instanceof LockedException)
                ? ErrorCode.ACCOUNT_DISABLED
                : ErrorCode.UNAUTHORIZED;
        String message = (ex instanceof BadCredentialsException)
                ? "Invalid username/email or password"
                : ex.getMessage();
        log.warn("Authentication failed at [{}]: {}", request.getRequestURI(), ex.getMessage());
        return buildErrorResponse(errorCode, message, request.getRequestURI(), null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Response<Void>> handleAccessDeniedException(
            AccessDeniedException ex,
            HttpServletRequest request
    ) {
        log.warn("Access denied at [{}]: {}", request.getRequestURI(), ex.getMessage());
        return buildErrorResponse(
                ErrorCode.FORBIDDEN,
                ResponseMessages.FORBIDDEN,
                request.getRequestURI(),
                null
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Response<Void>> handleUnexpectedException(
            Exception ex,
            HttpServletRequest request
    ) {
        log.error("Unhandled exception at [{}]", request.getRequestURI(), ex);
        return buildErrorResponse(
                ErrorCode.INTERNAL_SERVER_ERROR,
                ResponseMessages.INTERNAL_SERVER_ERROR,
                request.getRequestURI(),
                null
        );
    }

    private ResponseEntity<Response<Void>> buildErrorResponse(
            ErrorCode errorCode,
            String message,
            String path,
            List<ErrorDetails.ValidationError> validationErrors
    ) {
        HttpStatus status = errorCode.getHttpStatus();
        Response<Void> body = Response.error(status, errorCode.getCode(), message, path, validationErrors);
        return ResponseEntity.status(status).body(body);
    }

    private ErrorDetails.ValidationError toValidationError(FieldError fieldError) {
        return ErrorDetails.ValidationError.builder()
                .field(fieldError.getField())
                .message(fieldError.getDefaultMessage())
                .rejectedValue(fieldError.getRejectedValue())
                .build();
    }

    private ErrorDetails.ValidationError toValidationError(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath().toString();
        String fieldName = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
        return ErrorDetails.ValidationError.builder()
                .field(fieldName)
                .message(violation.getMessage())
                .rejectedValue(violation.getInvalidValue())
                .build();
    }
}
