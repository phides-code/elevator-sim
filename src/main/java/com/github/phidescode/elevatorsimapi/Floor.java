package com.github.phidescode.elevatorsimapi;

/**
 * Represents a single floor in the building. Each floor has a unique number,
 * a set of call buttons, and a direction indicator light.
 */
public class Floor {

    private final FloorNumber floorNumber;
    private final CallButton callButton;
    private DirectionIndicator directionIndicator;

    /**
     * Constructs a new Floor.
     *
     * @param floorNumber The type-safe identifier for the floor.
     */
    public Floor(FloorNumber floorNumber) {
        this.floorNumber = floorNumber;
        this.callButton = new CallButton();
        this.directionIndicator = DirectionIndicator.OFF; // The indicator is initially off.
    }

    /**
     * Gets the floor number.
     * @return The FloorNumber object representing the floor's identifier.
     */
    public FloorNumber getFloorNumber() {
        return floorNumber;
    }

    /**
     * Gets the call button panel for this floor.
     * @return The CallButton object.
     */
    public CallButton getCallButton() {
        return callButton;
    }

    /**
     * Gets the current state of the direction indicator light.
     * @return The DirectionIndicator enum value (UP, DOWN, or OFF).
     */
    public DirectionIndicator getDirectionIndicator() {
        return directionIndicator;
    }

    /**
     * Sets the state of the direction indicator light.
     * This would be controlled by an approaching elevator.
     * @param directionIndicator The new state for the indicator.
     */
    public void setDirectionIndicator(DirectionIndicator directionIndicator) {
        this.directionIndicator = directionIndicator;
    }

    @Override
    public String toString() {
        return "Floor{" +
                "floorNumber=" + floorNumber.value() +
                ", callButton=" + callButton +
                ", directionIndicator=" + directionIndicator +
                '}';
    }
}