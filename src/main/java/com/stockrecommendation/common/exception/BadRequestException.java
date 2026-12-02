package com.stockrecommendation.common.exception;

import com.stockrecommendation.common.constant.ErrorCode;

import java.util.Map;

/**
 * Thrown when a client request contains invalid arguments, parameters, or state.
 */
public class BadRequestException extends SRPException {

    public BadRequestException(String message) {
        super(ErrorCode.BAD_REQUEST, message);
    }

    public BadRequestException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public BadRequestException(ErrorCode errorCode, String message, Map<String, Object> metadata) {
        super(errorCode, message, metadata);
    }
}
