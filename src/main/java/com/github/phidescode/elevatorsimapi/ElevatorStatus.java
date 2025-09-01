package com.github.phidescode.elevatorsimapi;

/**
 * Represents the operational status of an elevator.
 */
public enum ElevatorStatus {
    /**
     * The elevator is currently in motion between floors.
     */
    MOVING,

    /**
     * The elevator is not moving and is at a floor, typically with its doors open,
     * allowing passengers to board or alight.
     */
    STOPPED,

    /**
     * The elevator is not moving, has no pending requests, and is waiting for a call.
     * Its doors are shut.
     */
    IDLE
}