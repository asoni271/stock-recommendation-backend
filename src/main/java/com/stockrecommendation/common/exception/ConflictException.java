package com.stockrecommendation.common.exception;

import com.stockrecommendation.common.constant.ErrorCode;

/**
 * Thrown when an operation conflicts with the current state of a resource.
 */
public class ConflictException extends SRPException {

    public ConflictException(String message) {
        super(ErrorCode.RESOURCE_CONFLICT, message);
    }

    public ConflictException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }
}
