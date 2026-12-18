package dev.alonso.ocao.utils;

public record Range<T extends Comparable<T>>(T min, T max) {

    public static <T extends Comparable<T>> Range<T> of(T min, T max) {
        return new Range<>(min, max);
    }

    public static <T extends Comparable<T>> Range<T> from(T min) {
        return new Range<>(min, null);
    }

    public static <T extends Comparable<T>> Range<T> to(T max) {
        return new Range<>(null, max);
    }

    public static <T extends Comparable<T>> Range<T> all() {
        return new Range<>(null, null);
    }

    public boolean isIncluded(T value) {
        return (min == null || min.compareTo(value) <= 0)
                && (max == null || max.compareTo(value) >= 0);
    }
}