package com.github.phidescode.elevatorsimapi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * A single elevator car: status, doors, cabin panel, riders, travel direction,
 * and an ordered stop list (SCAN: ascending when going up, descending when
 * going
 * down).
 */
public class Elevator {

    private static final String FORMAT_STRING = "│ %-3s │ %-7s │ %-7s │ %-7s │ %-9s │ %-12s │ %-20s │";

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
     * button panel. The car starts {@link ElevatorStatus#IDLE} with doors shut
     * on the lowest floor, which is always {@code "1"}.
     *
     * @param id          The unique ID for this elevator.
     * @param buttonPanel The button panel for this elevator.
     */
    public Elevator(int id, ButtonPanel buttonPanel) {
        this.id = id;
        this.buttonPanel = buttonPanel;
        this.status = ElevatorStatus.IDLE;
        this.doorStatus = DoorStatus.DOORS_SHUT;
        this.currentFloor = new FloorNumber("1");
        this.peopleInElevator = new CopyOnWriteArrayList<>();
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

    /**
     * Gets the car's current travel direction.
     *
     * @return {@link DirectionIndicator#UP}, {@link DirectionIndicator#DOWN},
     *         or {@link DirectionIndicator#OFF} when idle with no plan.
     */
    public DirectionIndicator getTravelDirection() {
        return travelDirection;
    }

    /**
     * Gets the ordered list of floors this car still plans to serve.
     *
     * @return An unmodifiable view of the stop list (nearest next stop first).
     */
    public List<FloorNumber> getStops() {
        return Collections.unmodifiableList(stopList);
    }

    /**
     * Records a stop request. Same-floor requests are ignored. When idle
     * ({@link DirectionIndicator#OFF}), sets travel direction toward the
     * request. While already directed, only a floor ahead on that path is
     * inserted. A floor behind the car stays out of the list; the lit cabin
     * lamp holds it until {@link #arrive(Floor)} adopts it at the end of the run.
     *
     * @param requestedFloor The floor to stop at.
     */
    public void requestStop(FloorNumber requestedFloor) {
        if (requestedFloor.equals(currentFloor)) {
            return;
        }

        if (travelDirection == DirectionIndicator.OFF) {
            setTravelDirection(isAbove(requestedFloor, currentFloor)
                    ? DirectionIndicator.UP
                    : DirectionIndicator.DOWN);
        }

        if (!stopList.contains(requestedFloor) && isOnPath(requestedFloor)) {
            stopList.add(requestedFloor);
            stopList.sort(stopOrder());
        }
    }

    /**
     * Leaves the current floor toward the next stop: status
     * {@link ElevatorStatus#MOVING}, doors shut. Clears only the hall call that
     * matches {@link #travelDirection}, and turns the departure floor's direction
     * indicator off.
     *
     * @param departureFloor The floor being left (hall call and indicator updated
     *                       here).
     */
    public void depart(Floor departureFloor) {
        setStatus(ElevatorStatus.MOVING);
        setDoorStatus(DoorStatus.DOORS_SHUT);
        CallButton hall = departureFloor.getCallButton();
        if (travelDirection == DirectionIndicator.UP) {
            hall.setUpPressed(false);
        } else if (travelDirection == DirectionIndicator.DOWN) {
            hall.setDownPressed(false);
        }
        departureFloor.setDirectionIndicator(DirectionIndicator.OFF);
    }

    /**
     * Opens the doors for a hall call on the floor where this car is already
     * idle. Direction becomes {@code direction}, status
     * {@link ElevatorStatus#STOPPED}, doors open. The matching hall button is
     * cleared and the floor indicator shows {@code direction}.
     *
     * @param floor     The floor the car is standing on.
     * @param direction {@link DirectionIndicator#UP} or
     *                  {@link DirectionIndicator#DOWN}.
     */
    public void openForHallCall(Floor floor, DirectionIndicator direction) {
        setTravelDirection(direction);
        setStatus(ElevatorStatus.STOPPED);
        setDoorStatus(DoorStatus.DOORS_OPEN);
        CallButton hall = floor.getCallButton();
        if (direction == DirectionIndicator.UP) {
            hall.setUpPressed(false);
        } else if (direction == DirectionIndicator.DOWN) {
            hall.setDownPressed(false);
        }
        floor.setDirectionIndicator(direction);
    }

    /**
     * Stops at the current floor: status {@link ElevatorStatus#STOPPED}, doors
     * open. Clears the cabin button for this floor and removes it from the stop
     * list. When that empties the list, the hall button for the direction just
     * served is cleared. The car then reverses if the opposite hall button is
     * lit, or if this floor cannot continue in the current direction (no UP on
     * the top floor, no DOWN on the bottom), clearing the opposite button when
     * reversing. Remaining lit cabin lamps are then adopted: direction turns
     * toward them and each becomes a stop. The arrival floor's direction
     * indicator is set to the car's travel direction after that.
     *
     * @param arrivalFloor The floor being served (hall call and indicator updated
     *                     here).
     */
    public void arrive(Floor arrivalFloor) {
        setStatus(ElevatorStatus.STOPPED);
        setDoorStatus(DoorStatus.DOORS_OPEN);
        buttonPanel.clearButton(currentFloor);
        stopList.remove(currentFloor);

        CallButton hall = arrivalFloor.getCallButton();
        if (stopList.isEmpty() && travelDirection == DirectionIndicator.UP) {
            hall.setUpPressed(false);
            if (hall.isDownPressed() || !hall.hasUp()) {
                setTravelDirection(DirectionIndicator.DOWN);
                hall.setDownPressed(false);
            }
        } else if (stopList.isEmpty() && travelDirection == DirectionIndicator.DOWN) {
            hall.setDownPressed(false);
            if (hall.isUpPressed() || !hall.hasDown()) {
                setTravelDirection(DirectionIndicator.UP);
                hall.setUpPressed(false);
            }
        }
        adoptLitCabinLamps();

        arrivalFloor.setDirectionIndicator(travelDirection);
    }

    /**
     * Moves the car one floor in the current travel direction. Does not arrive;
     * the caller should invoke {@link #arrive(Floor)} when
     * {@link #getCurrentFloor()} equals {@link #getNextStop()}.
     */
    public void advanceOneFloor() {
        int increment = travelDirection == DirectionIndicator.DOWN ? -1 : 1;
        FloorNumber nextFloor = new FloorNumber(
                String.valueOf(Integer.parseInt(currentFloor.value()) + increment));
        setCurrentFloor(nextFloor);
    }

    /**
     * Ends the door dwell at the current floor. First clears any riders on
     * {@code floor} who already arrived. With no stops left the car parks:
     * status {@link ElevatorStatus#IDLE}, doors shut, travel direction and floor
     * indicator off. Otherwise it leaves for the next stop via
     * {@link #depart(Floor)}, keeping its travel direction.
     *
     * @param floor The floor the car is dwelling at.
     */
    public void onDwellElapsed(Floor floor) {
        floor.removeArrivedPeople();

        if (stopList.isEmpty()) {
            setStatus(ElevatorStatus.IDLE);
            setDoorStatus(DoorStatus.DOORS_SHUT);
            setTravelDirection(DirectionIndicator.OFF);
            floor.setDirectionIndicator(DirectionIndicator.OFF);
            return;
        }

        depart(floor);
    }

    /**
     * Exchanges people at {@code floor}. First, every rider whose destination is
     * this floor leaves the car, is marked arrived (name shown in green), and
     * stands on the floor. Then everyone on the floor whose destination is ahead
     * in the car's travel direction boards; with direction
     * {@link DirectionIndicator#OFF} nobody boards. Call after
     * {@link #arrive(Floor)} so a reverse there decides who boards. The stop
     * list and cabin buttons are not touched.
     *
     * @param floor The floor the car is stopped at.
     * @return One arrival notice per rider who stepped off; empty if nobody did.
     */
    public List<String> exchangePassengers(Floor floor) {
        List<Person> steppingOff = peopleInElevator.stream()
                .filter(person -> person.getDestinationFloor().equals(floor.getFloorNumber()))
                .toList();

        peopleInElevator.removeAll(steppingOff);
        steppingOff.forEach(person -> {
            person.markArrived();
            floor.addPerson(person);
        });

        List<Person> boarding = floor.getPeople().stream()
                .filter(this::isHeadedToward)
                .toList();

        boarding.forEach(person -> {
            floor.removePerson(person);
            addPerson(person);
        });

        return steppingOff.stream()
                .map(Person::toArrivalNotice)
                .toList();
    }

    /**
     * Whether {@code person} can walk onto this car right now: doors open on
     * {@code floor} and the car is headed toward their destination.
     *
     * @param floor  The floor the person is standing on.
     * @param person The person wishing to board.
     * @return {@code true} if the car is open on {@code floor} and moving toward
     *         {@code person}'s destination.
     */
    public boolean canBoard(FloorNumber floor, Person person) {
        return doorStatus == DoorStatus.DOORS_OPEN
                && currentFloor.equals(floor)
                && isHeadedToward(person);
    }

    private boolean isHeadedToward(Person person) {
        return travelDirection != DirectionIndicator.OFF
                && isOnPath(person.getDestinationFloor());
    }

    private void setTravelDirection(DirectionIndicator travelDirection) {
        this.travelDirection = travelDirection;
    }

    /**
     * When the stop list is empty, turns toward each remaining lit cabin lamp
     * and records it with {@link #requestStop(FloorNumber)}. A lamp below means
     * {@link DirectionIndicator#DOWN}; a lamp above means
     * {@link DirectionIndicator#UP}.
     */
    private void adoptLitCabinLamps() {
        if (!stopList.isEmpty()) {
            return;
        }

        for (FloorNumber floor : buttonPanel.getPressedFloors()) {
            if (isAbove(currentFloor, floor)) {
                setTravelDirection(DirectionIndicator.DOWN);
            } else if (isAbove(floor, currentFloor)) {
                setTravelDirection(DirectionIndicator.UP);
            }
            requestStop(floor);
        }
    }

    /**
     * @return {@code true} if floor {@code a} is numerically above floor {@code b}.
     */
    private boolean isAbove(FloorNumber a, FloorNumber b) {
        return Integer.parseInt(a.value()) > Integer.parseInt(b.value());
    }

    /**
     * Whether {@code requestedFloor} lies ahead of {@link #currentFloor} in the
     * current travel direction (below when going down, above when going up).
     */
    private boolean isOnPath(FloorNumber requestedFloor) {
        return travelDirection == DirectionIndicator.DOWN
                ? isAbove(currentFloor, requestedFloor)
                : isAbove(requestedFloor, currentFloor);
    }

    /**
     * Comparator for the stop list: ascending for UP, descending for DOWN so
     * the next stop is always first.
     */
    private Comparator<FloorNumber> stopOrder() {
        Comparator<FloorNumber> byFloorNumber = Comparator.comparingInt(
                floor -> Integer.parseInt(floor.value()));
        return travelDirection == DirectionIndicator.DOWN
                ? byFloorNumber.reversed()
                : byFloorNumber;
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
        String nextStopLabel = (nextStop != null ? nextStop.value() : "---");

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
