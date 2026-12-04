package com.stockrecommendation.common.constant;

import java.util.Set;

public final class ApiConstants {

    private ApiConstants() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static final String API_V1_PREFIX = "/api/v1";
    public static final String AUTH_BASE_PATH = API_V1_PREFIX + "/auth";
    public static final String STOCKS_BASE_PATH = API_V1_PREFIX + "/stocks";
    public static final String ADMIN_STOCKS_BASE_PATH = API_V1_PREFIX + "/admin/stocks";
    public static final String ACTIVITIES_BASE_PATH = API_V1_PREFIX + "/activities";
    public static final String WATCHLISTS_BASE_PATH = API_V1_PREFIX + "/watchlists";
    public static final String RECOMMENDATIONS_BASE_PATH = API_V1_PREFIX + "/recommendations";

    public static final String ACTIVITY_TYPE_STOCK_SEARCHED = "STOCK_SEARCHED";
    public static final String ACTIVITY_TYPE_WATCHLIST_ADDED = "WATCHLIST_ADDED";
    public static final String ACTIVITY_TYPE_WATCHLIST_REMOVED = "WATCHLIST_REMOVED";

    public static final String ROLE_ADMIN = "ROLE_ADMIN";
    public static final String ROLE_USER = "ROLE_USER";

    public static final int DEFAULT_PAGE_NUMBER = 0;
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    public static final String DEFAULT_SORT_BY = "symbol";
    public static final String DEFAULT_SORT_DIRECTION = "asc";
    public static final String SORT_ASC = "asc";
    public static final String SORT_DESC = "desc";

    public static final Set<String> ALLOWED_STOCK_SORT_FIELDS = Set.of(
            "symbol",
            "companyName",
            "marketCap",
            "marketCapCategory",
            "active",
            "createdAt",
            "updatedAt"
    );
}
