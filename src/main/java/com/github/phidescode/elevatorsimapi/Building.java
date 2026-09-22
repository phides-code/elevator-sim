package com.github.phidescode.elevatorsimapi;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.jline.terminal.Terminal;

/**
 * Represents the entire building, containing all floors and elevators.
 */
public class Building {

    private final List<Floor> floors;
    private final List<Elevator> elevators;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    /**
     * Constructs a new Building with a specified number of floors and
     * elevators.
     *
     * @param numberOfFloors The total number of floors in the building.
     * @param numberOfElevators The total number of elevators in the building.
     */
    public Building(int numberOfFloors, int numberOfElevators) {
        if (numberOfFloors <= 1) {
            throw new IllegalArgumentException("Building must have at least 2 floors.");
        }

        // 1. Create floors first, using the new FloorNumber type.
        this.floors = IntStream.rangeClosed(1, numberOfFloors)
                .mapToObj(i -> new Floor(new FloorNumber(String.valueOf(i))))
                .collect(Collectors.toList());

        // 2. Create elevators, giving each one its own button panel and a starting floor.
        List<FloorNumber> floorNumbers = this.floors.stream()
                .map(Floor::getFloorNumber)
                .collect(Collectors.toList());

        // All elevators will start on the first floor.
        FloorNumber startingFloor = this.floors.get(0).getFloorNumber();

        this.elevators = IntStream.rangeClosed(1, numberOfElevators)
                .mapToObj(id -> {
                    ButtonPanel panel = new ButtonPanel(floorNumbers);
                    return new Elevator(id, panel, startingFloor);
                })
                .collect(Collectors.toList());
    }

    /**
     * Gets an unmodifiable list of all floors in the building.
     *
     * @return The list of floors.
     */
    public List<Floor> getFloors() {
        return Collections.unmodifiableList(floors);
    }

    /**
     * Gets an unmodifiable list of all elevators in the building.
     *
     * @return The list of elevators.
     */
    public List<Elevator> getElevators() {
        return Collections.unmodifiableList(elevators);
    }

    public void addPerson(FloorNumber start, FloorNumber destination, String name) {
        if (start.equals(destination)) {
            throw new IllegalArgumentException("Start and destination must be different.");
        }

        Floor startFloor = findFloor(start);
        findFloor(destination);

        Person person = new Person(name, start, destination, new FloorLocation(start));
        startFloor.addPerson(person);
    }

    /**
     * Displays the current state of the building in a terminal-friendly format.
     */
    public void displayState(Terminal terminal) {
        LocalDateTime now = LocalDateTime.now();
        String timeString = now.format(TIME_FORMATTER);

        terminal.writer().println("=".repeat(60));
        terminal.writer().println("🏢 BUILDING STATUS - " + timeString);
        terminal.writer().println("=".repeat(60));

        // Display floors from top to bottom (highest floor first)
        terminal.writer().println("\n📋 FLOORS:");
        terminal.writer().println("┌─────┬────────┬────────┬──────────────┬──────────────────────┐");
        terminal.writer().println("│Floor│   UP   │  DOWN  │   Indicator  │        People        │");
        terminal.writer().println("├─────┼────────┼────────┼──────────────┼──────────────────────┤");

        // Display floors in reverse order (top floor first)
        for (int i = floors.size() - 1; i >= 0; i--) {
            Floor floor = floors.get(i);
            terminal.writer().println(floor.toTerminalString());
        }

        terminal.writer().println("└─────┴────────┴────────┴──────────────┴──────────────────────┘");

        // Display elevators
        terminal.writer().println("\n🛗 ELEVATORS:");
        terminal.writer().println("┌─────┬─────────┬─────────┬─────────┬─────────────┬──────────────┬──────────────────────┐");
        terminal.writer().println("│ ID  │ Status  │ Doors   │ Current │ Destination │   Buttons    │        People        │");
        terminal.writer().println("├─────┼─────────┼─────────┼─────────┼─────────────┼──────────────┼──────────────────────┤");

        for (Elevator elevator : elevators) {
            String id = String.valueOf(elevator.getId());
            String status = switch (elevator.getStatus()) {
                case IDLE ->
                    "😴 IDLE";
                case MOVING ->
                    "🏃 MOVING";
                case STOPPED ->
                    "🛑 STOPPED";
            };
            String doors = elevator.getDoorStatus() == DoorStatus.DOORS_OPEN ? "🚪 OPEN" : "🚪 SHUT";
            String current = elevator.getCurrentFloor().value();
            FloorNumber destinationFloor = elevator.getDestinationFloor();
            String destination = destinationFloor != null ? destinationFloor.value() : "---";

            // Show pressed buttons (limited to first 3 for display)
            String buttons = elevator.getButtonPanel().getPressedFloors().stream()
                    .map(FloorNumber::value)
                    .limit(3)
                    .reduce((a, b) -> a + "," + b)
                    .orElse("none");
            if (elevator.getButtonPanel().getPressedFloors().size() > 3) {
                buttons += "...";
            }

            String people = Person.summarize(elevator.getPeople());

            terminal.writer().printf("│ %-3s │ %-7s │ %-7s │ %-7s │ %-11s │ %-12s │ %-20s │%n",
                    id, status, doors, current, destination, buttons, people);
        }

        terminal.writer().println("└─────┴─────────┴─────────┴─────────┴─────────────┴──────────────┴──────────────────────┘");
        terminal.writer().println("=".repeat(60));
    }

    private Floor findFloor(FloorNumber floorNumber) {
        return floors.stream()
                .filter(floor -> floor.getFloorNumber().equals(floorNumber))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                "Floor " + floorNumber.value() + " does not exist."));
    }
}
