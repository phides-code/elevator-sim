package com.github.phidescode.elevatorsimapi;

/**
 * A person's location inside a specific elevator car.
 *
 * @param elevatorId The elevator id (1-based).
 */
public record ElevatorLocation(int elevatorId) implements Location {

    /**
     * Compact constructor: elevator id must be at least 1.
     */
    public ElevatorLocation {
        if (elevatorId < 1) {
            throw new IllegalArgumentException("Elevator id must be at least 1.");
        }
    }
}
