package com.github.phidescode.elevatorsimapi;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ElevatorControllerTest {
    @Test
    void pressCabinButton_whenIdle_departsTowardRequestedFloor() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().get(0);
        FloorNumber three = new FloorNumber("3");

        controller.pressCabinButton(car.getId(), three);

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(car.getDoorStatus()).isEqualTo(DoorStatus.DOORS_SHUT);
        assertThat(car.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(car.getNextStop()).isEqualTo(three);
    }

    @Test
    void pressCabinButton_whenAlreadyMoving_addsStopWithoutDepartingAgain() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber five = new FloorNumber("5");
        FloorNumber three = new FloorNumber("3");
        FloorNumber two = new FloorNumber("2");
        Floor floorTwo = building.findFloor(two);

        floorTwo.getCallButton().setUpPressed(true);
        floorTwo.getCallButton().setDownPressed(true);

        controller.pressCabinButton(car.getId(), five);
        car.setCurrentFloor(two);

        controller.pressCabinButton(car.getId(), three);

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(car.getStops()).containsExactly(three, five);
        assertThat(car.getNextStop()).isEqualTo(three);
        assertThat(floorTwo.getCallButton().isUpPressed()).isTrue();
        assertThat(floorTwo.getCallButton().isDownPressed()).isTrue();
    }

    @Test
    void afterCabinDepart_oneFloorTick_advancesCurrentFloor() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();

        controller.pressCabinButton(car.getId(), new FloorNumber("5"));
        // car departed from 1 toward 5

        scheduler.tickFloorAdvance(); // runs the pending +2s callback once

        assertThat(car.getCurrentFloor()).isEqualTo(new FloorNumber("2"));
        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.MOVING);
    }

    @Test
    void afterCabinDepart_tickOntoNextStop_arrives() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();

        controller.pressCabinButton(car.getId(), new FloorNumber("2"));
        scheduler.tickFloorAdvance();

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.STOPPED);
        assertThat(car.getDoorStatus()).isEqualTo(DoorStatus.DOORS_OPEN);
        assertThat(car.getCurrentFloor()).isEqualTo(new FloorNumber("2"));
        assertThat(car.getNextStop()).isNull();
        assertThat(car.getStops()).isEmpty();
    }

    @Test
    void afterCabinDepart_twoTicksTowardFloor3_reachesFloor3AndArrives() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();

        controller.pressCabinButton(car.getId(), new FloorNumber("3"));
        scheduler.tickFloorAdvance();
        scheduler.tickFloorAdvance();

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.STOPPED);
        assertThat(car.getDoorStatus()).isEqualTo(DoorStatus.DOORS_OPEN);
        assertThat(car.getCurrentFloor()).isEqualTo(new FloorNumber("3"));
        assertThat(car.getNextStop()).isNull();
        assertThat(car.getStops()).isEmpty();
    }

    @Test
    void afterArrive_dwellTick_goesIdle() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber two = new FloorNumber("2");
        Floor floorTwo = building.findFloor(two);

        controller.pressCabinButton(car.getId(), two);
        scheduler.tickFloorAdvance(); // 1 → 2, arrive (STOPPED, doors open)
        scheduler.tickDwell(); // end of 10s dwell

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.IDLE);
        assertThat(car.getDoorStatus()).isEqualTo(DoorStatus.DOORS_SHUT);
        assertThat(car.getTravelDirection()).isEqualTo(DirectionIndicator.OFF);
        assertThat(floorTwo.getDirectionIndicator()).isEqualTo(DirectionIndicator.OFF);
    }

    @Test
    void afterArrive_dwellTick_whenMoreStops_departsAndContinues() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();

        controller.pressCabinButton(car.getId(), new FloorNumber("2"));
        controller.pressCabinButton(car.getId(), new FloorNumber("4")); // already moving after first — adds 4
        scheduler.tickFloorAdvance(); // arrive 2
        scheduler.tickDwell(); // should depart toward 4, not IDLE

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(car.getNextStop()).isEqualTo(new FloorNumber("4"));

        scheduler.tickFloorAdvance(); // must have been rescheduled
        assertThat(car.getCurrentFloor()).isEqualTo(new FloorNumber("3"));
        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.MOVING);
    }
}
