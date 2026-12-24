package dev.alonso.ocao.ratelimit;

public class RateLimiterUnavailableException extends RuntimeException {
    public RateLimiterUnavailableException(String message) {
        super(message);
    }

    public RateLimiterUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
