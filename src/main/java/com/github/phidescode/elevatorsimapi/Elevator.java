package com.github.phidescode.elevatorsimapi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a single elevator car within the building.
 */
public class Elevator {

    private static final String FORMAT_STRING = "│ %-3s │ %-7s │ %-7s │ %-7s │ %-11s │ %-12s │ %-20s │";

    private final int id;
    private final ButtonPanel buttonPanel;
    private ElevatorStatus status;
    private DoorStatus doorStatus;
    private FloorNumber currentFloor;
    private final List<Person> peopleInElevator;
    private DirectionIndicator travelDirection;
    private final List<FloorNumber> stopList;

    /**
     * Constructs a new Elevator with a unique identifier and its own internal
     * button panel. An elevator starts in an IDLE state with its doors shut at
     * a specified floor.
     *
     * @param id            The unique ID for this elevator.
     * @param buttonPanel   The button panel for this elevator.
     * @param startingFloor The initial floor the elevator is on.
     */
    public Elevator(int id, ButtonPanel buttonPanel, FloorNumber startingFloor) {
        this.id = id;
        this.buttonPanel = buttonPanel;
        this.status = ElevatorStatus.IDLE;
        this.doorStatus = DoorStatus.DOORS_SHUT;
        this.currentFloor = startingFloor;
        this.peopleInElevator = new ArrayList<>();
        this.travelDirection = DirectionIndicator.OFF;
        this.stopList = new ArrayList<>();
    }

    /**
     * Gets the unique ID of the elevator.
     *
     * @return The elevator's ID.
     */
    public int getId() {
        return id;
    }

    /**
     * Gets the internal button panel of the elevator.
     *
     * @return The elevator's ButtonPanel.
     */
    public ButtonPanel getButtonPanel() {
        return buttonPanel;
    }

    /**
     * Gets the current operational status of the elevator.
     *
     * @return The elevator's status (IDLE, MOVING, STOPPED).
     */
    public ElevatorStatus getStatus() {
        return status;
    }

    /**
     * Sets the operational status of the elevator.
     *
     * @param status The new status.
     */
    public void setStatus(ElevatorStatus status) {
        this.status = status;
    }

    /**
     * Gets the current status of the elevator doors.
     *
     * @return The door status (DOORS_OPEN, DOORS_SHUT).
     */
    public DoorStatus getDoorStatus() {
        return doorStatus;
    }

    /**
     * Sets the status of the elevator doors.
     *
     * @param doorStatus The new door status.
     */
    public void setDoorStatus(DoorStatus doorStatus) {
        this.doorStatus = doorStatus;
    }

    /**
     * Gets the floor the elevator is currently at.
     *
     * @return The elevator's current floor.
     */
    public FloorNumber getCurrentFloor() {
        return currentFloor;
    }

    /**
     * Sets the current floor of the elevator. This should be updated as it
     * moves.
     *
     * @param currentFloor The new current floor.
     */
    public void setCurrentFloor(FloorNumber currentFloor) {
        this.currentFloor = currentFloor;
    }

    /**
     * Next stop on the plan (first entry in the stop list).
     *
     * @return The next stop floor, or null if there are no stops.
     */
    public FloorNumber getNextStop() {
        return stopList.isEmpty() ? null : stopList.getFirst();
    }

    /**
     * Places a person in this elevator and updates their location.
     *
     * @param person The person to add.
     */
    public void addPerson(Person person) {
        this.peopleInElevator.add(person);
        person.setLocation(new ElevatorLocation(this.id));
    }

    /**
     * Gets the people currently riding this elevator.
     *
     * @return An unmodifiable list of people in the car.
     */
    public List<Person> getPeople() {
        return Collections.unmodifiableList(peopleInElevator);
    }

    public DirectionIndicator getTravelDirection() {
        return travelDirection;
    }

    public List<FloorNumber> getStops() {
        return Collections.unmodifiableList(stopList);
    }

    public void requestStop(FloorNumber requestedFloor) {
        if (requestedFloor.equals(currentFloor)) {
            return;
        }

        if (travelDirection == DirectionIndicator.OFF) {
            travelDirection = isAbove(requestedFloor, currentFloor)
                    ? DirectionIndicator.UP
                    : DirectionIndicator.DOWN;
        }
        if (!stopList.contains(requestedFloor)) {
            stopList.add(requestedFloor);
            // later: insert in SCAN order instead of plain add
        }
    }

    private boolean isAbove(FloorNumber a, FloorNumber b) {
        return Integer.parseInt(a.value()) > Integer.parseInt(b.value());
    }

    @Override
    public String toString() {
        FloorNumber nextStop = getNextStop();
        String nextStopLabel = (nextStop != null ? nextStop.value() : "none");

        return "Elevator{"
                + "id=" + id
                + ", status=" + status
                + ", doorStatus=" + doorStatus
                + ", currentFloor=" + currentFloor.value()
                + ", nextStop=" + nextStopLabel
                + ", " + buttonPanel
                + '}';
    }

    /**
     * Formats this elevator for the status table. The first line includes car
     * state and the first rider (or {@code none}); additional riders each get
     * their own continuation line with blank leading columns.
     *
     * @return One or more table rows ready to print.
     */
    public List<String> toTerminalLines() {
        List<String> labels = Person.tripLabels(peopleInElevator);

        String statusLabel = switch (status) {
            case IDLE ->
                "IDLE";
            case MOVING ->
                "MOVING";
            case STOPPED ->
                "STOPPED";
        };
        String doors = doorStatus == DoorStatus.DOORS_OPEN ? "OPEN" : "SHUT";
        FloorNumber nextStop = getNextStop();
        String nextStopLabel = (nextStop != null ? nextStop.value() : "none");

        // Show pressed buttons (limited to first 3 for display)
        String buttons = buttonPanel.getPressedFloors().stream()
                .map(FloorNumber::value)
                .limit(3)
                .reduce((a, b) -> a + "," + b)
                .orElse("none");
        if (buttonPanel.getPressedFloors().size() > 3) {
            buttons += "...";
        }

        List<String> lines = new ArrayList<>();

        for (int i = 0; i < labels.size(); i++) {
            String peopleCell = labels.get(i);

            if (i == 0) {
                lines.add(String.format(FORMAT_STRING,
                        String.valueOf(id),
                        statusLabel,
                        doors,
                        currentFloor.value(),
                        nextStopLabel,
                        buttons,
                        peopleCell));
            } else {
                lines.add(String.format(FORMAT_STRING,
                        "", "", "", "", "", "",
                        peopleCell));
            }
        }

        return lines;
    }
}
