package com.github.phidescode.elevatorsimapi;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Coordinates elevator motion against the building: cabin and hall requests,
 * which car takes a hall call, and depart/arrive side effects. Owns the path
 * from a button press to domain operations on {@link Elevator} and
 * {@link Floor}.
 */
public class ElevatorController {

    private final Building building;
    private final MotionScheduler scheduler;
    private final Queue<String> notices = new ConcurrentLinkedQueue<>();

    /**
     * @param building  The building whose elevators and floors this controller
     *                  drives.
     * @param scheduler Runs floor advances and dwells when tests (or a live clock)
     *                  tick it.
     */
    public ElevatorController(Building building, MotionScheduler scheduler) {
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
     * the floor as a stop when a car can take it. Prefers a car already moving in
     * {@code direction} with the floor still ahead; otherwise the nearest idle
     * car, and the lowest id when distances tie. If no car can take it, the
     * button stays lit until a car becomes idle and picks it up. An idle car
     * departs toward the call. An idle car already on that floor opens its doors
     * in the call's direction and exchanges passengers there.
     *
     * @param callingFloorNumber The floor where the hall button was pressed.
     * @param direction          {@link DirectionIndicator#UP} or
     *                           {@link DirectionIndicator#DOWN}.
     */
    public void handleHallCall(FloorNumber callingFloorNumber, DirectionIndicator direction) {
        Floor callingFloor = building.findFloor(callingFloorNumber);

        if (direction == DirectionIndicator.UP) {
            callingFloor.getCallButton().setUpPressed(true);
        } else if (direction == DirectionIndicator.DOWN) {
            callingFloor.getCallButton().setDownPressed(true);
        }

        Optional<Elevator> car = getBestElevator(callingFloorNumber, direction);
        car.ifPresent(chosen -> {
            if (chosen.getStatus() == ElevatorStatus.IDLE
                    && chosen.getCurrentFloor().equals(callingFloorNumber)) {
                chosen.openForHallCall(callingFloor, direction);
                exchangeAndRecord(chosen, callingFloor);
                dwellAt(chosen, callingFloor);
                return;
            }
            assignStop(chosen, callingFloorNumber);
        });
    }

    /**
     * Removes and returns the arrival notices collected since the last call.
     *
     * @return Notices in the order riders stepped off; empty if none.
     */
    public List<String> drainNotices() {
        List<String> drained = new ArrayList<>();
        String notice;
        while ((notice = notices.poll()) != null) {
            drained.add(notice);
        }
        return drained;
    }

    /**
     * Chooses the car for a hall call: nearest car already moving in
     * {@code direction} with the floor ahead, otherwise
     * {@link #getNearestIdleElevator(FloorNumber)}. Empty when no car can take it.
     */
    private Optional<Elevator> getBestElevator(FloorNumber callingFloorNumber, DirectionIndicator direction) {
        int call = Integer.parseInt(callingFloorNumber.value());

        Optional<Elevator> enRoute = building.getElevators().stream()
                .filter(car -> isAheadOnTrip(car, callingFloorNumber, direction))
                .min(Comparator
                        .comparingInt((Elevator car) -> distanceFrom(car, call))
                        .thenComparingInt(Elevator::getId));

        return enRoute.or(() -> getNearestIdleElevator(callingFloorNumber));
    }

    /**
     * Nearest {@link ElevatorStatus#IDLE} car to {@code callingFloorNumber}.
     * Equal distances go to the lowest id. Empty when no car is idle.
     */
    private Optional<Elevator> getNearestIdleElevator(FloorNumber callingFloorNumber) {
        int call = Integer.parseInt(callingFloorNumber.value());

        return building.getElevators().stream()
                .filter(car -> car.getStatus() == ElevatorStatus.IDLE)
                .min(Comparator
                        .comparingInt((Elevator car) -> distanceFrom(car, call))
                        .thenComparingInt(Elevator::getId));
    }

    /**
     * Whether {@code car} is {@link ElevatorStatus#MOVING} in {@code direction}
     * and {@code call} is still ahead of its current floor.
     */
    private boolean isAheadOnTrip(Elevator car, FloorNumber call, DirectionIndicator direction) {
        if (car.getStatus() != ElevatorStatus.MOVING || car.getTravelDirection() != direction) {
            return false;
        }
        int callFloor = floorValue(call);
        int current = floorValue(car.getCurrentFloor());
        return direction == DirectionIndicator.UP ? callFloor > current : callFloor < current;
    }

    /**
     * @return The numeric value of {@code floor}.
     */
    private int floorValue(FloorNumber floor) {
        return Integer.parseInt(floor.value());
    }

    /**
     * @return How many floors {@code car} is from numeric floor {@code call}.
     */
    private int distanceFrom(Elevator car, int call) {
        return Math.abs(floorValue(car.getCurrentFloor()) - call);
    }

    /**
     * Records {@code floor} on the car. If the car is {@link ElevatorStatus#IDLE}
     * and the floor is not the one it is already on, departs and schedules the
     * first floor advance.
     */
    private void assignStop(Elevator car, FloorNumber floor) {
        car.requestStop(floor);
        if (car.getStatus() == ElevatorStatus.IDLE && car.getNextStop() != null) {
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
     * floor is the next stop; otherwise queues another advance. After arrival,
     * exchanges passengers, records deliveries on {@link Building}, and keeps
     * arrival notices for {@link #drainNotices()}. After dwell, a car that is
     * still moving gets another advance. A car that goes idle picks up the
     * nearest lit hall call, if any.
     */
    private void onFloorAdvance(Elevator elevator) {
        elevator.advanceOneFloor();
        if (elevator.getCurrentFloor().equals(elevator.getNextStop())) {
            Floor arrivalFloor = building.findFloor(elevator.getCurrentFloor());

            elevator.arrive(arrivalFloor);
            exchangeAndRecord(elevator, arrivalFloor);
            dwellAt(elevator, arrivalFloor);
        } else {
            scheduleNextFloorAdvance(elevator);
        }
    }

    /**
     * After the doors have been open at {@code floor}, parks the car or sends it
     * on. A car that is still moving gets another floor advance. A car that goes
     * idle picks up the nearest lit hall call, if any.
     */
    private void dwellAt(Elevator elevator, Floor floor) {
        scheduler.scheduleDwell(() -> {
            elevator.onDwellElapsed(floor);
            if (elevator.getStatus() == ElevatorStatus.MOVING) {
                scheduleNextFloorAdvance(elevator);
            } else {
                assignWaitingHallCall(elevator);
            }
        });
    }

    /**
     * Assigns the lit hall call nearest to {@code car}. Does nothing when no call
     * is lit. An idle car then departs toward that floor.
     */
    private void assignWaitingHallCall(Elevator car) {
        int here = floorValue(car.getCurrentFloor());

        building.getFloors().stream()
                .filter(floor -> floor.getCallButton().isUpPressed()
                        || floor.getCallButton().isDownPressed())
                .min(Comparator.comparingInt(floor -> Math.abs(floorValue(floor.getFloorNumber()) - here)))
                .ifPresent(floor -> assignStop(car, floor.getFloorNumber()));
    }

    private void exchangeAndRecord(Elevator elevator, Floor floor) {
        List<String> arrivedNotices = elevator.exchangePassengers(floor);
        notices.addAll(arrivedNotices);
        building.recordDelivered(arrivedNotices.size());
    }
}
