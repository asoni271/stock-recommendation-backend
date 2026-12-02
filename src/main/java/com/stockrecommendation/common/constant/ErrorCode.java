package com.stockrecommendation.common.constant;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 400 Bad Request
    BAD_REQUEST("SRP_400_BAD_REQUEST", HttpStatus.BAD_REQUEST, "Bad request"),
    VALIDATION_ERROR("SRP_400_VALIDATION", HttpStatus.BAD_REQUEST, ResponseMessages.VALIDATION_FAILED),
    INVALID_ARGUMENT("SRP_400_INVALID_ARGUMENT", HttpStatus.BAD_REQUEST, ResponseMessages.INVALID_REQUEST_PARAMETER),
    TYPE_MISMATCH("SRP_400_TYPE_MISMATCH", HttpStatus.BAD_REQUEST, "Invalid parameter type"),
    MISSING_PARAMETER("SRP_400_MISSING_PARAMETER", HttpStatus.BAD_REQUEST, ResponseMessages.MISSING_REQUEST_PARAMETER),
    MALFORMED_REQUEST("SRP_400_MALFORMED_REQUEST", HttpStatus.BAD_REQUEST, ResponseMessages.MALFORMED_REQUEST),
    INVALID_ACTIVITY_TYPE("SRP_400_INVALID_ACTIVITY_TYPE", HttpStatus.BAD_REQUEST, "Invalid or unsupported activity type"),

    // 401 Unauthorized & 403 Forbidden
    UNAUTHORIZED("SRP_401_UNAUTHORIZED", HttpStatus.UNAUTHORIZED, ResponseMessages.UNAUTHORIZED),
    INVALID_TOKEN("SRP_401_INVALID_TOKEN", HttpStatus.UNAUTHORIZED, "Invalid or expired authentication token"),
    FORBIDDEN("SRP_403_FORBIDDEN", HttpStatus.FORBIDDEN, ResponseMessages.FORBIDDEN),
    ACCOUNT_DISABLED("SRP_403_ACCOUNT_DISABLED", HttpStatus.FORBIDDEN, "User account is disabled or locked"),

    // 404 Not Found
    RESOURCE_NOT_FOUND("SRP_404_NOT_FOUND", HttpStatus.NOT_FOUND, ResponseMessages.RESOURCE_NOT_FOUND),
    STOCK_NOT_FOUND("SRP_404_STOCK_NOT_FOUND", HttpStatus.NOT_FOUND, "Stock not found"),
    EXCHANGE_NOT_FOUND("SRP_404_EXCHANGE_NOT_FOUND", HttpStatus.NOT_FOUND, "Exchange not found"),
    SECTOR_NOT_FOUND("SRP_404_SECTOR_NOT_FOUND", HttpStatus.NOT_FOUND, "Sector not found"),
    INDUSTRY_NOT_FOUND("SRP_404_INDUSTRY_NOT_FOUND", HttpStatus.NOT_FOUND, "Industry not found"),
    WATCHLIST_NOT_FOUND("SRP_404_WATCHLIST_NOT_FOUND", HttpStatus.NOT_FOUND, "Watchlist not found"),
    WATCHLIST_ITEM_NOT_FOUND("SRP_404_WATCHLIST_ITEM_NOT_FOUND", HttpStatus.NOT_FOUND, "Stock not found in watchlist"),
    ENDPOINT_NOT_FOUND("SRP_404_ENDPOINT_NOT_FOUND", HttpStatus.NOT_FOUND, ResponseMessages.ENDPOINT_NOT_FOUND),

    // 405 Method Not Allowed
    METHOD_NOT_ALLOWED("SRP_405_METHOD_NOT_ALLOWED", HttpStatus.METHOD_NOT_ALLOWED, ResponseMessages.METHOD_NOT_ALLOWED),

    // 409 Conflict
    RESOURCE_CONFLICT("SRP_409_CONFLICT", HttpStatus.CONFLICT, "Resource already exists or conflicts with current state"),
    STOCK_ALREADY_EXISTS("SRP_409_STOCK_EXISTS", HttpStatus.CONFLICT, "Stock already exists on this exchange"),
    STOCK_DELETION_NOT_ALLOWED("SRP_409_STOCK_DELETE_DENIED", HttpStatus.CONFLICT, "Stock cannot be deleted due to business rules"),
    EVENT_ID_CONFLICT("SRP_409_EVENT_ID_CONFLICT", HttpStatus.CONFLICT, "Event ID is already associated with another user"),
    WATCHLIST_ALREADY_EXISTS("SRP_409_WATCHLIST_EXISTS", HttpStatus.CONFLICT, "Watchlist with this name already exists"),
    WATCHLIST_ITEM_ALREADY_EXISTS("SRP_409_WATCHLIST_ITEM_EXISTS", HttpStatus.CONFLICT, "Stock is already in this watchlist"),

    // 500 Internal Server Error
    INTERNAL_SERVER_ERROR("SRP_500_INTERNAL_ERROR", HttpStatus.INTERNAL_SERVER_ERROR, ResponseMessages.INTERNAL_SERVER_ERROR);

    private final String code;
    private final HttpStatus httpStatus;
    private final String defaultMessage;
}
