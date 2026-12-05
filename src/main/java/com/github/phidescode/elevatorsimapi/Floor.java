package com.github.phidescode.elevatorsimapi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Represents a single floor in the building. Each floor has a unique number, a
 * set of call buttons, and a direction indicator light.
 */
public class Floor {

    private static final int PEOPLE_COLUMN_WIDTH = 20;
    private static final String FORMAT_STRING = "│ %-3s │ %-6s │ %-6s │ %-12s │ %-20s │";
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
        this(floorNumber, true, true);
    }

    public Floor(FloorNumber floorNumber, boolean hasUp, boolean hasDown) {
        this.floorNumber = floorNumber;
        this.callButton = new CallButton(hasUp, hasDown);
        this.directionIndicator = DirectionIndicator.OFF;
        this.peopleOnFloor = new CopyOnWriteArrayList<>();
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

    /**
     * Gets the people currently on this floor.
     *
     * @return An unmodifiable list of people waiting on this floor.
     */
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

    /**
     * Places a person on this floor and updates their location.
     *
     * @param person The person to add.
     */
    public void addPerson(Person person) {
        this.peopleOnFloor.add(person);
        person.setLocation(new FloorLocation(this.floorNumber));
    }

    /**
     * Removes a person from this floor, e.g. when they board an elevator.
     *
     * @param person The person leaving the floor.
     */
    public void removePerson(Person person) {
        peopleOnFloor.remove(person);
    }

    /**
     * Removes everyone on this floor who has already arrived at their destination,
     * leaving waiting riders untouched.
     */
    public void removeArrivedPeople() {
        peopleOnFloor.removeIf(Person::hasArrived);
    }

    /**
     * Formats this floor for the status table. The first line includes floor
     * state and the first person (or {@code none}); additional people each get
     * their own continuation line with blank leading columns.
     *
     * @return One or more table rows ready to print.
     */
    public List<String> toTerminalLines() {
        List<String> labels = Person.tripLabels(peopleOnFloor);
        String upStatus = formatCallButton(callButton.hasUp(), callButton.isUpPressed());
        String downStatus = formatCallButton(callButton.hasDown(), callButton.isDownPressed());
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
            String peopleCell = padToVisibleWidth(labels.get(i));

            if (i == 0) {
                lines.add(String.format(
                        FORMAT_STRING,
                        floorNumber.value(),
                        upStatus,
                        downStatus,
                        indicator,
                        peopleCell));
            } else {
                lines.add(String.format(
                        FORMAT_STRING,
                        "", "", "", "", peopleCell));
            }
        }
        return lines;
    }

    /**
     * Pads {@code cell} to the People column width as seen on screen. Color
     * codes take no space in the terminal, so they are not counted.
     */
    private static String padToVisibleWidth(String cell) {
        int visibleLength = cell.replaceAll("\u001B\\[[0-9;]*m", "").length();
        return cell + " ".repeat(Math.max(0, PEOPLE_COLUMN_WIDTH - visibleLength));
    }

    private static String formatCallButton(boolean present, boolean pressed) {
        if (!present) {
            return "-";
        }
        return pressed ? "*" : "o";
    }
}
