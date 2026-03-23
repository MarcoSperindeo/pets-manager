package com.petsmanager.application.utils;

/**
 * Sanitizes the {@code limit} query parameter to a safe, bounded integer.
 */
public final class LimitUtils {

    public static final int DEFAULT = 20;
    public static final int MIN = 1;
    public static final int MAX = 50;

    private LimitUtils() {
    }

    public static int sanitize(Integer limit) {
        if (limit == null) return DEFAULT;
        if (limit < MIN) return MIN;
        if (limit > MAX) return MAX;
        return limit;
    }
}
