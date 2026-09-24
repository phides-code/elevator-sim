package com.github.phidescode.elevatorsimapi;

import java.util.List;
import java.util.stream.Collectors;

public class Person {

    final private String name;
    final private FloorNumber startFloor;
    final private FloorNumber destinationFloor;
    private Location location;

    public Person(String name, FloorNumber start, FloorNumber destination, Location location) {
        this.name = name;
        this.startFloor = start;
        this.destinationFloor = destination;
        this.location = location;
    }

    public String getName() {
        return name;
    }

    public FloorNumber getStartFloor() {
        return startFloor;
    }

    public FloorNumber getDestinationFloor() {
        return destinationFloor;
    }

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    /**
     * Compact trip label for terminal tables, e.g. {@code Alice→7}.
     */
    public String toTripLabel() {
        return name + "→" + destinationFloor.value();
    }

    public static List<String> tripLabels(List<Person> people) {
        if (people.isEmpty()) {
            return List.of("none");
        }

        return people.stream()
                .map(Person::toTripLabel)
                .toList();
    }

    public static String summarize(List<Person> people) {
        if (people.isEmpty()) {
            return "none";
        }

        return people.stream()
                .map(Person::toTripLabel)
                .collect(Collectors.joining(", "));
    }
}
