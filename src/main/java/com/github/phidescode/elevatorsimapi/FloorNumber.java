package com.github.phidescode.elevatorsimapi;

/**
 * A type-safe representation of a floor's identifier. Using a record provides
 * immutability, clarity, and automatic implementation of equals(), hashCode(),
 * and toString().
 *
 * <p>Floors are numbered from {@code "1"} upward ({@code "1"}, {@code "2"}, …).
 * The lowest floor is always {@code "1"}.
 *
 * @param value Numeric floor label as a string (e.g. {@code "1"}, {@code "10"}).
 */
public record FloorNumber(String value) {
    /**
     * Compact constructor: value cannot be null or blank.
     */
    public FloorNumber {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Floor number value cannot be null or blank.");
        }
    }
}