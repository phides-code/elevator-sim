package com.github.phidescode.elevatorsimapi;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Represents the entire building, containing all floors and elevators.
 */
public class Building {

    private final List<Floor> floors;
    private final List<Elevator> elevators;

    /**
     * Constructs a new Building with a specified number of floors and elevators.
     *
     * @param numberOfFloors    The total number of floors in the building.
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
     * @return The list of floors.
     */
    public List<Floor> getFloors() {
        return Collections.unmodifiableList(floors);
    }

    /**
     * Gets an unmodifiable list of all elevators in the building.
     * @return The list of elevators.
     */
    public List<Elevator> getElevators() {
        return Collections.unmodifiableList(elevators);
    }
}