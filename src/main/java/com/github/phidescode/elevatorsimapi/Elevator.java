package com.github.phidescode.elevatorsimapi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a single elevator car within the building.
 */
public class Elevator {

    private final int id;
    private final ButtonPanel buttonPanel;
    private ElevatorStatus status;
    private DoorStatus doorStatus;
    private FloorNumber currentFloor;
    private FloorNumber destinationFloor; // Can be null if IDLE
    private final List<Person> peopleInElevator;

    /**
     * Constructs a new Elevator with a unique identifier and its own internal
     * button panel. An elevator starts in an IDLE state with its doors shut at
     * a specified floor.
     *
     * @param id The unique ID for this elevator.
     * @param buttonPanel The button panel for this elevator.
     * @param startingFloor The initial floor the elevator is on.
     */
    public Elevator(int id, ButtonPanel buttonPanel, FloorNumber startingFloor) {
        this.id = id;
        this.buttonPanel = buttonPanel;
        this.status = ElevatorStatus.IDLE;
        this.doorStatus = DoorStatus.DOORS_SHUT;
        this.currentFloor = startingFloor;
        this.destinationFloor = null;
        this.peopleInElevator = new ArrayList<>();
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
     * Gets the elevator's primary destination.
     *
     * @return The destination floor, or null if there is no destination.
     */
    public FloorNumber getDestinationFloor() {
        return destinationFloor;
    }

    /**
     * Sets the elevator's primary destination.
     *
     * @param destinationFloor The new destination, or null to clear it.
     */
    public void setDestinationFloor(FloorNumber destinationFloor) {
        this.destinationFloor = destinationFloor;
    }

    public void addPerson(Person person) {
        this.peopleInElevator.add(person);
        person.setLocation(new ElevatorLocation(this.id));
    }

    public List<Person> getPeople() {
        return Collections.unmodifiableList(peopleInElevator);
    }

    @Override
    public String toString() {
        return "Elevator{"
                + "id=" + id
                + ", status=" + status
                + ", doorStatus=" + doorStatus
                + ", currentFloor=" + currentFloor.value()
                + ", destination=" + (destinationFloor != null ? destinationFloor.value() : "none")
                + ", " + buttonPanel
                + '}';
    }
}
