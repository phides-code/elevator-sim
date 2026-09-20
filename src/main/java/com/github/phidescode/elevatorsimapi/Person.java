package com.github.phidescode.elevatorsimapi;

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
}
