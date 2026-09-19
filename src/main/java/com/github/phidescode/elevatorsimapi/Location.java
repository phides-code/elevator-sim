package com.github.phidescode.elevatorsimapi;

/**
 * Where a person currently is: on a floor or in an elevator.
 */
public sealed interface Location permits FloorLocation, ElevatorLocation {
}
