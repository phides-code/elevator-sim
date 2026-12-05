package com.github.phidescode.elevatorsimapi;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.jline.terminal.Terminal;

/**
 * Represents the entire building, containing all floors and elevators.
 * Floors are numbered from 1 (lowest) upward. Every elevator starts on floor 1.
 */
public class Building {

    static final int MAX_ACTIVE_RIDERS = 60;
    static final int MAX_NAME_LENGTH = 32;
    private final List<Floor> floors;
    private final List<Elevator> elevators;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    private final AtomicInteger deliveredCount = new AtomicInteger();

    /**
     * Constructs a new Building with a specified number of floors and
     * elevators.
     *
     * @param numberOfFloors    The total number of floors in the building.
     * @param numberOfElevators The total number of elevators in the building.
     */
    public Building(int numberOfFloors, int numberOfElevators) {
        if (numberOfFloors <= 1) {
            throw new IllegalArgumentException("Building must have at least 2 floors.");
        }

        // Floors 1..N (1 is always the lowest).
        this.floors = IntStream.rangeClosed(1, numberOfFloors)
                .mapToObj(i -> new Floor(
                        new FloorNumber(String.valueOf(i)),
                        i < numberOfFloors,
                        i > 1))
                .collect(Collectors.toList());

        // Each elevator gets a full button panel and starts on floor 1.
        List<FloorNumber> floorNumbers = this.floors.stream()
                .map(Floor::getFloorNumber)
                .collect(Collectors.toList());

        this.elevators = IntStream.rangeClosed(1, numberOfElevators)
                .mapToObj(id -> {
                    ButtonPanel panel = new ButtonPanel(floorNumbers);
                    return new Elevator(id, panel);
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

    /**
     * Creates a person and places them directly into an open car already
     * dwelling on {@code start} and headed toward {@code destination}, or onto
     * the start floor if no such car is open.
     *
     * @param start       Floor where the person appears.
     * @param destination Floor they want to reach (must differ from start).
     * @param name        Display name for the person (at most
     *                    {@value #MAX_NAME_LENGTH} characters).
     * @throws IllegalArgumentException if {@code name} is null or too long, the
     *                                  building already holds
     *                                  {@value #MAX_ACTIVE_RIDERS} active
     *                                  riders, start equals destination, or
     *                                  either floor does not exist in this
     *                                  building.
     */
    public void addPerson(FloorNumber start, FloorNumber destination, String name) {
        if (name == null || name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "Name must be at most " + MAX_NAME_LENGTH + " characters.");
        }
        if (countActiveRiders() >= MAX_ACTIVE_RIDERS) {
            throw new IllegalArgumentException("Building is full.");
        }
        if (start.equals(destination)) {
            throw new IllegalArgumentException("Start and destination must be different.");
        }
        Floor startFloor = findFloor(start);
        findFloor(destination);

        Person person = new Person(name, start, destination, new FloorLocation(start));
        elevators.stream()
                .filter(car -> car.canBoard(start, person))
                .findFirst()
                .ifPresentOrElse(
                        car -> car.addPerson(person),
                        () -> startFloor.addPerson(person));
    }

    /**
     * Displays the current state of the building in a terminal-friendly format.
     *
     * @param terminal The terminal to write status tables to.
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
            for (String line : floor.toTerminalLines()) {
                terminal.writer().println(line);
            }
        }

        terminal.writer().println("└─────┴────────┴────────┴──────────────┴──────────────────────┘");

        // Display elevators
        terminal.writer().println("\n🛗 ELEVATORS:");
        terminal.writer()
                .println("┌─────┬─────────┬─────────┬─────────┬───────────┬──────────────┬──────────────────────┐");
        terminal.writer()
                .println("│ ID  │ Status  │ Doors   │ Current │ Next Stop │   Buttons    │        People        │");
        terminal.writer()
                .println("├─────┼─────────┼─────────┼─────────┼───────────┼──────────────┼──────────────────────┤");

        for (Elevator elevator : elevators) {
            for (String line : elevator.toTerminalLines()) {
                terminal.writer().println(line);
            }
        }

        terminal.writer()
                .println("└─────┴─────────┴─────────┴─────────┴───────────┴──────────────┴──────────────────────┘");
        terminal.writer().println("=".repeat(60));
    }

    /**
     * Looks up a floor by number.
     *
     * @param floorNumber The floor identifier to find.
     * @return The matching floor.
     * @throws IllegalArgumentException if no such floor exists.
     */
    public Floor findFloor(FloorNumber floorNumber) {
        return floors.stream()
                .filter(floor -> floor.getFloorNumber().equals(floorNumber))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Floor " + floorNumber.value() + " does not exist."));
    }

    /**
     * Looks up an elevator by id.
     *
     * @param elevatorId The elevator id to find.
     * @return The matching elevator.
     * @throws IllegalArgumentException if no such elevator exists.
     */
    public Elevator findElevator(int elevatorId) {
        return elevators.stream()
                .filter(elevator -> elevator.getId() == elevatorId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Elevator " + elevatorId + " does not exist."));
    }

    /**
     * Records how many riders just reached their destination.
     *
     * @param count Number of riders who stepped off at their destination.
     */
    public void recordDelivered(int count) {
        deliveredCount.addAndGet(count);
    }

    /**
     * Gets the total number of riders delivered to their destinations so far.
     *
     * @return Cumulative delivered rider count.
     */
    public int getDeliveredCount() {
        return deliveredCount.get();
    }

    /**
     * Counts riders who have not yet arrived at their destination across all
     * floors and elevator cars.
     *
     * @return Number of active (unarrived) riders currently in the building.
     */
    public long countActiveRiders() {
        long onFloors = floors.stream()
                .flatMap(floor -> floor.getPeople().stream())
                .filter(person -> !person.hasArrived())
                .count();
        long inCars = elevators.stream()
                .flatMap(car -> car.getPeople().stream())
                .count();
        return onFloors + inCars;
    }
}
