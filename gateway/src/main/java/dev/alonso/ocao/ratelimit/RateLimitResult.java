package dev.alonso.ocao.ratelimit;

public record RateLimitResult(boolean allowed, int limit, long remaining, long retryAfterSeconds) {}

