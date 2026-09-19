package com.github.phidescode.elevatorsimapi;

public record FloorLocation(FloorNumber floor) implements Location {

    public FloorLocation {
        if (floor == null) {
            throw new IllegalArgumentException("Floor location requires a floor.");
        }
    }
}
