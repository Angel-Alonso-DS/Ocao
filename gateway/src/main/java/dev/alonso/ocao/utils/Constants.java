package dev.alonso.ocao.utils;

public final class Constants {
    private Constants() {}
    public static final String PROJECT_ATTR = "authenticatedProject";
    public static final String TRACE_ID_HEADER = "X-Trace-Id";
    public static final String CACHE_STATUS_HEADER = "X-Cache-Status";
    public static final String RETRY_AFTER_HEADER = "Retry-After";
    public static final String RATE_LIMIT_LIMIT_HEADER = "X-RateLimit-Limit";
    public static final String RATE_LIMIT_REMAINING_HEADER = "X-RateLimit-Remaining";
}
