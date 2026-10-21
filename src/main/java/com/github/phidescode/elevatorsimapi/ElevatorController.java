package com.github.phidescode.elevatorsimapi;

/**
 * Coordinates elevator motion against the building: cabin and hall requests,
 * floor lookups, and depart/arrive side effects. Owns the path from a button
 * press to domain operations on {@link Elevator} and {@link Floor}.
 */
public class ElevatorController {

    private final Building building;
    private final InstantMotionScheduler scheduler;

    /**
     * @param building The building whose elevators and floors this controller
     *                 drives.
     */
    public ElevatorController(Building building, InstantMotionScheduler scheduler) {
        this.building = building;
        this.scheduler = scheduler;
    }

    /**
     * Handles a cabin floor button press: lights the button and records the stop.
     * If the car is {@link ElevatorStatus#IDLE}, also departs from its current
     * floor toward that stop. While moving or stopped, only the stop is added
     * (no second depart).
     *
     * @param elevatorId             The id of the elevator whose cabin panel was
     *                               pressed.
     * @param destinationFloorNumber The floor requested inside the car.
     */
    public void pressCabinButton(int elevatorId, FloorNumber destinationFloorNumber) {
        Elevator elevator = building.findElevator(elevatorId);

        elevator.getButtonPanel().pressButton(destinationFloorNumber);
        elevator.requestStop(destinationFloorNumber);

        if (elevator.getStatus() == ElevatorStatus.IDLE) {
            Floor departureFloor = building.findFloor(elevator.getCurrentFloor());

            elevator.depart(departureFloor);
            scheduleNextFloorAdvance(elevator);
        }
    }

    private void scheduleNextFloorAdvance(Elevator elevator) {
        scheduler.scheduleFloorAdvance(() -> onFloorAdvance(elevator));
    }

    private void onFloorAdvance(Elevator elevator) {
        elevator.advanceOneFloor();
        if (elevator.getCurrentFloor().equals(elevator.getNextStop())) {
            Floor arrivalFloor = building.findFloor(elevator.getCurrentFloor());

            elevator.arrive(arrivalFloor);

            scheduler.scheduleDwell(() -> {
                elevator.onDwellElapsed(arrivalFloor);
                if (elevator.getStatus() == ElevatorStatus.MOVING) {
                    scheduleNextFloorAdvance(elevator);
                }
            });
        } else {
            scheduleNextFloorAdvance(elevator);
        }
    }
}
