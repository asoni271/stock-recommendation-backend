package com.stockrecommendation.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Uniform API envelope for both success and error responses across all REST endpoints.
 *
 * @param <T> payload type for successful responses
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Response<T> {

    private boolean success;
    private int status;
    private String message;
    private T data;
    private ErrorDetails error;
    private Instant timestamp;

    public static <T> Response<T> success(T data) {
        return success(HttpStatus.OK, "Success", data);
    }

    public static <T> Response<T> success(String message, T data) {
        return success(HttpStatus.OK, message, data);
    }

    public static <T> Response<T> success(HttpStatus httpStatus, String message, T data) {
        return Response.<T>builder()
                .success(true)
                .status(httpStatus.value())
                .message(message)
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    public static <T> Response<T> error(HttpStatus httpStatus, String errorCode, String message, String path) {
        return error(httpStatus, errorCode, message, path, null, null);
    }

    public static <T> Response<T> error(
            HttpStatus httpStatus,
            String errorCode,
            String message,
            String path,
            List<ErrorDetails.ValidationError> validationErrors
    ) {
        return error(httpStatus, errorCode, message, path, validationErrors, null);
    }

    public static <T> Response<T> error(
            HttpStatus httpStatus,
            String errorCode,
            String message,
            String path,
            List<ErrorDetails.ValidationError> validationErrors,
            Map<String, Object> metadata
    ) {
        ErrorDetails errorDetails = ErrorDetails.builder()
                .code(errorCode)
                .path(path)
                .validationErrors(validationErrors != null && !validationErrors.isEmpty() ? validationErrors : null)
                .metadata(metadata != null && !metadata.isEmpty() ? metadata : null)
                .build();

        return Response.<T>builder()
                .success(false)
                .status(httpStatus.value())
                .message(message)
                .error(errorDetails)
                .timestamp(Instant.now())
                .build();
    }
}
