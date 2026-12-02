package com.stockrecommendation.common.exception;

import com.stockrecommendation.common.constant.ErrorCode;
import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.Collections;
import java.util.Map;

/**
 * Base runtime exception for all domain and application errors in the Stock Recommendation Platform.
 */
@Getter
public class SRPException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Map<String, Object> metadata;

    public SRPException(String message) {
        this(ErrorCode.INTERNAL_SERVER_ERROR, message);
    }

    public SRPException(ErrorCode errorCode) {
        this(errorCode, errorCode.getDefaultMessage(), null, null);
    }

    public SRPException(ErrorCode errorCode, String message) {
        this(errorCode, message, null, null);
    }

    public SRPException(ErrorCode errorCode, String message, Throwable cause) {
        this(errorCode, message, null, cause);
    }

    public SRPException(ErrorCode errorCode, String message, Map<String, Object> metadata) {
        this(errorCode, message, metadata, null);
    }

    public SRPException(ErrorCode errorCode, String message, Map<String, Object> metadata, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode != null ? errorCode : ErrorCode.INTERNAL_SERVER_ERROR;
        this.metadata = metadata != null ? Collections.unmodifiableMap(metadata) : null;
    }

    public HttpStatus getHttpStatus() {
        return errorCode.getHttpStatus();
    }
}
