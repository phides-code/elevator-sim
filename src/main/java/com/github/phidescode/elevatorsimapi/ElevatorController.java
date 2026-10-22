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
     * @param building  The building whose elevators and floors this controller
     *                  drives.
     * @param scheduler Runs floor advances and dwells when tests (or a live clock)
     *                  tick it.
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

        assignStop(elevator, destinationFloorNumber);
    }

    /**
     * Handles a hall call: lights the up or down button on that floor and assigns
     * the floor as a stop. An idle car departs toward it.
     *
     * @param callingFloorNumber The floor where the hall button was pressed.
     * @param direction          {@link DirectionIndicator#UP} or
     *                           {@link DirectionIndicator#DOWN}.
     */
    public void callHall(FloorNumber callingFloorNumber, DirectionIndicator direction) {
        Floor callingFloor = building.findFloor(callingFloorNumber);

        if (direction == DirectionIndicator.UP) {
            callingFloor.getCallButton().setUpPressed(true);
        } else if (direction == DirectionIndicator.DOWN) {
            callingFloor.getCallButton().setDownPressed(true);
        }

        Elevator car = building.getElevators().getFirst();

        assignStop(car, callingFloorNumber);
    }

    /**
     * Records {@code floor} on the car. If the car is {@link ElevatorStatus#IDLE},
     * departs from its current floor and schedules the first floor advance.
     */
    private void assignStop(Elevator car, FloorNumber floor) {
        car.requestStop(floor);
        if (car.getStatus() == ElevatorStatus.IDLE) {
            Floor departureFloor = building.findFloor(car.getCurrentFloor());
            car.depart(departureFloor);
            scheduleNextFloorAdvance(car);
        }
    }

    /**
     * Queues one floor step for {@code elevator}. The step runs on the next
     * floor-advance tick.
     */
    private void scheduleNextFloorAdvance(Elevator elevator) {
        scheduler.scheduleFloorAdvance(() -> onFloorAdvance(elevator));
    }

    /**
     * Moves {@code elevator} one floor. Arrives and schedules a dwell when that
     * floor is the next stop; otherwise queues another advance. After dwell, a car
     * that is moving again gets another advance.
     */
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
