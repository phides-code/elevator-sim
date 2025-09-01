package com.github.phidescode.elevatorsimapi;

/**
 * A type-safe representation of a floor's identifier. Using a record provides
 * immutability, clarity, and automatic implementation of equals(), hashCode(),
 * and toString().
 *
 * @param value The actual identifier for the floor (e.g., "1", "G", "P2").
 */
public record FloorNumber(String value) {
    /**
     * A compact constructor to enforce validation. A floor number cannot be null or blank.
     */
    public FloorNumber {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Floor number value cannot be null or blank.");
        }
    }
}