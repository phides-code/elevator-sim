package com.github.phidescode.elevatorsimapi;

public record ElevatorLocation(int elevatorId) implements Location {

    public ElevatorLocation {
        if (elevatorId < 1) {
            throw new IllegalArgumentException("Elevator id must be at least 1.");
        }
    }
}
