package com.github.phidescode.elevatorsimapi;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Represents the panel of floor buttons inside an elevator.
 */
public class ButtonPanel {

    // A map of floor numbers to their button state (true=pressed/lit, false=off).
    // Using ConcurrentHashMap is a good practice for thread-safe operations.
    private final Map<FloorNumber, Boolean> floorButtons;

    /**
     * Constructs a button panel, creating a button for each floor in the building.
     * @param floorNumbers The list of all floor identifiers in the building.
     */
    public ButtonPanel(List<FloorNumber> floorNumbers) {
        // Initialize the map with all floor buttons set to 'off' (false).
        this.floorButtons = new ConcurrentHashMap<>();
        for (FloorNumber floorNumber : floorNumbers) {
            this.floorButtons.put(floorNumber, false);
        }
    }

    /**
     * Simulates pressing a button on the panel, causing it to light up.
     * @param floorNumber The floor number of the button to press.
     */
    public void pressButton(FloorNumber floorNumber) {
        if (floorButtons.containsKey(floorNumber)) {
            floorButtons.put(floorNumber, true);
        }
    }

    /**
     * Clears a button's lit state, e.g., after the elevator arrives at the floor.
     * @param floorNumber The floor number of the button to clear.
     */
    public void clearButton(FloorNumber floorNumber) {
        if (floorButtons.containsKey(floorNumber)) {
            floorButtons.put(floorNumber, false);
        }
    }

    /**
     * Checks if a specific floor button is currently pressed (lit).
     * @param floorNumber The floor number to check.
     * @return true if the button is pressed, false otherwise.
     */
    public boolean isButtonPressed(FloorNumber floorNumber) {
        return floorButtons.getOrDefault(floorNumber, false);
    }

    /**
     * Gets a set of all floor numbers for which the button is currently pressed.
     * @return An unmodifiable set of floor numbers that have been requested.
     */
    public Set<FloorNumber> getPressedFloors() {
        return floorButtons.entrySet().stream()
                .filter(Map.Entry::getValue)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    @Override
    public String toString() {
        return "ButtonPanel{" +
                "requests=" + getPressedFloors() +
                '}';
    }
}