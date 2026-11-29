package com.github.phidescode.elevatorsimapi;

import java.util.List;

/**
 * A person traveling between floors. Tracks their trip and current location (on
 * a floor or in an elevator).
 */
public class Person {

    private static final String GREEN = "\u001B[32m";
    private static final String RESET = "\u001B[0m";
    private boolean arrived;

    final private String name;
    final private FloorNumber startFloor;
    final private FloorNumber destinationFloor;
    private Location location;

    /**
     * Creates a person with a trip and an initial location.
     *
     * @param name        The person's display name.
     * @param start       The floor where their trip begins.
     * @param destination The floor they want to reach.
     * @param location    Where they currently are.
     */
    public Person(String name, FloorNumber start, FloorNumber destination, Location location) {
        this.name = name;
        this.startFloor = start;
        this.destinationFloor = destination;
        this.location = location;
    }

    /**
     * @return The person's display name.
     */
    public String getName() {
        return name;
    }

    /**
     * @return The floor where their trip begins.
     */
    public FloorNumber getStartFloor() {
        return startFloor;
    }

    /**
     * @return The floor they want to reach.
     */
    public FloorNumber getDestinationFloor() {
        return destinationFloor;
    }

    /**
     * @return Where the person currently is (floor or elevator).
     */
    public Location getLocation() {
        return location;
    }

    /**
     * Updates where the person currently is (e.g. when boarding an elevator).
     *
     * @param location The new location.
     */
    public void setLocation(Location location) {
        this.location = location;
    }

    /**
     * Marks this person as having reached their destination. From then on
     * {@link #toTripLabel()} shows their name in green.
     */
    public void markArrived() {
        this.arrived = true;
    }

    /**
     * @return {@code true} once this person has reached their destination.
     */
    public boolean hasArrived() {
        return arrived;
    }

    /**
     * Compact trip label for terminal tables, e.g. {@code Alice→7}. The name is
     * green once the person has arrived.
     *
     * @return Name and destination floor as a short display string.
     */
    public String toTripLabel() {
        String shownName = arrived ? GREEN + name + RESET : name;
        return shownName + "→" + destinationFloor.value();
    }

    /**
     * One-line arrival message with only the name colored green, e.g.
     * {@code Alice arrived on floor 7}.
     *
     * @return The notice text.
     */
    public String toArrivalNotice() {
        return GREEN + name + RESET + " arrived on floor " + destinationFloor.value();
    }

    /**
     * Labels for table People cells: {@code none} when empty, otherwise one
     * trip label per person (for one-person-per-line rendering).
     *
     * @param people People to summarize; may be empty.
     * @return A non-empty list of display labels.
     */
    public static List<String> tripLabels(List<Person> people) {
        if (people.isEmpty()) {
            return List.of("none");
        }

        return people.stream()
                .map(Person::toTripLabel)
                .toList();
    }
}
