package com.github.phidescode.elevatorsimapi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a single floor in the building. Each floor has a unique number, a
 * set of call buttons, and a direction indicator light.
 */
public class Floor {

    private final FloorNumber floorNumber;
    private final CallButton callButton;
    private DirectionIndicator directionIndicator;
    private final List<Person> peopleOnFloor;

    /**
     * Constructs a new Floor.
     *
     * @param floorNumber The type-safe identifier for the floor.
     */
    public Floor(FloorNumber floorNumber) {
        this.floorNumber = floorNumber;
        this.callButton = new CallButton();
        this.directionIndicator = DirectionIndicator.OFF; // The indicator is initially off.
        this.peopleOnFloor = new ArrayList<>();
    }

    /**
     * Gets the floor number.
     *
     * @return The FloorNumber object representing the floor's identifier.
     */
    public FloorNumber getFloorNumber() {
        return floorNumber;
    }

    /**
     * Gets the call button panel for this floor.
     *
     * @return The CallButton object.
     */
    public CallButton getCallButton() {
        return callButton;
    }

    /**
     * Gets the current state of the direction indicator light.
     *
     * @return The DirectionIndicator enum value (UP, DOWN, or OFF).
     */
    public DirectionIndicator getDirectionIndicator() {
        return directionIndicator;
    }

    public List<Person> getPeople() {
        return Collections.unmodifiableList(peopleOnFloor);
    }

    /**
     * Sets the state of the direction indicator light. This would be controlled
     * by an approaching elevator.
     *
     * @param directionIndicator The new state for the indicator.
     */
    public void setDirectionIndicator(DirectionIndicator directionIndicator) {
        this.directionIndicator = directionIndicator;
    }

    public void addPerson(Person person) {
        this.peopleOnFloor.add(person);
        person.setLocation(new FloorLocation(this.floorNumber));
    }

    /**
     * Returns a formatted string representation of this floor for terminal
     * display.
     *
     * @return A formatted string showing floor number, button states, and
     * direction indicator.
     */
    public String toTerminalString() {
        return toTerminalLines().getFirst();
    }

    @Override
    public String toString() {
        return "Floor{"
                + "floorNumber=" + floorNumber.value()
                + ", callButton=" + callButton
                + ", directionIndicator=" + directionIndicator
                + '}';
    }

    public List<String> toTerminalLines() {
        List<String> labels = Person.tripLabels(peopleOnFloor);
        String upStatus = callButton.isUpPressed() ? "*" : "o";
        String downStatus = callButton.isDownPressed() ? "*" : "o";
        String indicator = switch (directionIndicator) {
            case UP ->
                "UP";
            case DOWN ->
                "DOWN";
            case OFF ->
                "OFF";
        };

        List<String> lines = new ArrayList<>();
        for (int i = 0; i < labels.size(); i++) {
            String peopleCell = labels.get(i);
            if (i == 0) {
                lines.add(String.format(
                        "│ %-3s │ %-6s │ %-6s │ %-12s │ %-20s │",
                        floorNumber.value(),
                        upStatus,
                        downStatus,
                        indicator,
                        peopleCell));
            } else {
                lines.add(String.format(
                        "│ %-3s │ %-6s │ %-6s │ %-12s │ %-20s │",
                        "", "", "", "", peopleCell));
            }
        }
        return lines;
    }
}
