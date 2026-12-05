package com.github.phidescode.elevatorsimapi;

import java.util.List;

/**
 * Serializable view of a {@link Building}'s current state, delivered-rider
 * count, and auto-spawner status for {@code GET /state}.
 */
public record BuildingSnapshot(
        List<FloorSnapshot> floors,
        List<CarSnapshot> cars,
        int deliveredCount,
        boolean spawning,
        int maxActiveRiders) {

    /**
     * Captures a snapshot with spawner fields defaulted to paused ({@code false})
     * and cap {@code 0}.
     */
    public static BuildingSnapshot of(Building building) {
        return of(building, false, 0);
    }

    /**
     * Captures a snapshot including live spawner running state and active-rider
     * cap.
     */
    public static BuildingSnapshot of(Building building, boolean spawning, int maxActiveRiders) {
        List<FloorSnapshot> topDown = building.getFloors().reversed().stream()
                .map(floor -> new FloorSnapshot(
                        floor.getFloorNumber().value(),
                        floor.getCallButton().hasUp(),
                        floor.getCallButton().hasDown(),
                        floor.getCallButton().isUpPressed(),
                        floor.getCallButton().isDownPressed(),
                        floor.getDirectionIndicator(),
                        floor.getPeople().stream()
                                .map(person -> new PersonSnapshot(
                                        person.getName(),
                                        person.getDestinationFloor().value(),
                                        person.hasArrived()))
                                .toList()))
                .toList();
        List<CarSnapshot> cars = building.getElevators().stream()
                .map(BuildingSnapshot::carSnapshot)
                .toList();
        return new BuildingSnapshot(
                topDown,
                cars,
                building.getDeliveredCount(),
                spawning,
                maxActiveRiders);
    }

    private static CarSnapshot carSnapshot(Elevator elevator) {
        FloorNumber next = elevator.getNextStop();
        return new CarSnapshot(
                elevator.getId(),
                elevator.getStatus(),
                elevator.getCurrentFloor().value(),
                elevator.getDoorStatus(),
                elevator.getTravelDirection(),
                next == null ? null : next.value(),
                elevator.getButtonPanel().getPressedFloors().stream()
                        .map(FloorNumber::value)
                        .sorted()
                        .toList(),
                elevator.getPeople().stream()
                        .map(person -> new PersonSnapshot(
                                person.getName(),
                                person.getDestinationFloor().value(),
                                person.hasArrived()))
                        .toList());
    }
}