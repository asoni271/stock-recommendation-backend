package com.stockrecommendation.common.exception;

import com.stockrecommendation.common.constant.ErrorCode;

import java.util.Map;

/**
 * Thrown when a requested domain resource does not exist.
 */
public class ResourceNotFoundException extends SRPException {

    public ResourceNotFoundException(String message) {
        super(ErrorCode.RESOURCE_NOT_FOUND, message);
    }

    public ResourceNotFoundException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public ResourceNotFoundException(String resourceName, String fieldName, Object fieldValue) {
        this(ErrorCode.RESOURCE_NOT_FOUND, resourceName, fieldName, fieldValue);
    }

    public ResourceNotFoundException(ErrorCode errorCode, String resourceName, String fieldName, Object fieldValue) {
        super(
                errorCode,
                String.format("%s not found with %s: '%s'", resourceName, fieldName, fieldValue),
                Map.of("resource", resourceName, "field", fieldName, "value", String.valueOf(fieldValue))
        );
    }
}
