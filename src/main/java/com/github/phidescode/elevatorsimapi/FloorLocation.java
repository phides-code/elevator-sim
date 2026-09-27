package com.github.phidescode.elevatorsimapi;

/**
 * A person's location on a specific floor.
 *
 * @param floor The floor where the person is waiting or standing.
 */
public record FloorLocation(FloorNumber floor) implements Location {

    /**
     * Compact constructor: floor must be non-null.
     */
    public FloorLocation {
        if (floor == null) {
            throw new IllegalArgumentException("Floor location requires a floor.");
        }
    }
}
