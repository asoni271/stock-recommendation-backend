package com.stockrecommendation.common.constant;

public final class ResponseMessages {

    private ResponseMessages() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // Success messages
    public static final String LOGIN_SUCCESS = "Authentication successful";
    public static final String TOKEN_REFRESHED = "Access token refreshed successfully";
    public static final String LOGOUT_SUCCESS = "Logged out successfully";
    public static final String STOCKS_FETCHED = "Stocks fetched successfully";
    public static final String STOCK_FETCHED = "Stock fetched successfully";
    public static final String STOCK_SEARCH_COMPLETED = "Stocks search completed successfully";
    public static final String STOCKS_BY_EXCHANGE_FETCHED = "Stocks for exchange fetched successfully";
    public static final String STOCKS_BY_SECTOR_FETCHED = "Stocks for sector fetched successfully";
    public static final String STOCK_DETAILS_FETCHED = "Stock details fetched successfully";
    public static final String STOCK_CREATED = "Stock created successfully";
    public static final String STOCK_UPDATED = "Stock updated successfully";
    public static final String STOCK_ACTIVATED = "Stock activated successfully";
    public static final String STOCK_DEACTIVATED = "Stock deactivated successfully";
    public static final String STOCK_DELETED = "Stock deleted successfully";
    public static final String ACTIVITY_RECORDED = "User activity recorded successfully";
    public static final String ACTIVITY_ALREADY_RECORDED = "User activity already recorded";
    public static final String WATCHLIST_CREATED = "Watchlist created successfully";
    public static final String WATCHLISTS_FETCHED = "Watchlists fetched successfully";
    public static final String WATCHLIST_DETAILS_FETCHED = "Watchlist details fetched successfully";
    public static final String WATCHLIST_STOCK_ADDED = "Stock added to watchlist successfully";
    public static final String WATCHLIST_STOCK_REMOVED = "Stock removed from watchlist successfully";

    // Error messages
    public static final String VALIDATION_FAILED = "Request validation failed";
    public static final String MALFORMED_REQUEST = "Malformed JSON request or invalid field value";
    public static final String UNAUTHORIZED = "Authentication is required or credentials are invalid";
    public static final String FORBIDDEN = "You do not have permission to perform this action";
    public static final String INVALID_REQUEST_PARAMETER = "Invalid request parameter";
    public static final String MISSING_REQUEST_PARAMETER = "Required request parameter is missing";
    public static final String INVALID_SORT_FIELD = "Invalid sort field requested";
    public static final String INVALID_SORT_DIRECTION = "Sort direction must be 'asc' or 'desc'";
    public static final String KEYWORD_REQUIRED = "Search keyword must not be blank";
    public static final String RESOURCE_NOT_FOUND = "Requested resource was not found";
    public static final String ENDPOINT_NOT_FOUND = "Requested endpoint was not found";
    public static final String METHOD_NOT_ALLOWED = "HTTP method is not supported for this endpoint";
    public static final String INTERNAL_SERVER_ERROR = "An unexpected error occurred. Please try again later.";
}
