package com.github.phidescode.elevatorsimapi;

import java.util.List;

public record BuildingSnapshot(List<FloorSnapshot> floors, List<CarSnapshot> cars) {
    public static BuildingSnapshot of(Building building) {
        List<FloorSnapshot> topDown = building.getFloors().reversed().stream()
                .map(floor -> new FloorSnapshot(
                        floor.getFloorNumber().value(),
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
        return new BuildingSnapshot(topDown, cars);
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