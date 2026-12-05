package com.github.phidescode.elevatorsimapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

        scheduler.tickFloorAdvance();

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
        scheduler.tickFloorAdvance();
        scheduler.tickDwell();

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
        controller.pressCabinButton(car.getId(), new FloorNumber("4"));
        scheduler.tickFloorAdvance();
        scheduler.tickDwell();

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(car.getNextStop()).isEqualTo(new FloorNumber("4"));

        scheduler.tickFloorAdvance();
        assertThat(car.getCurrentFloor()).isEqualTo(new FloorNumber("3"));
        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.MOVING);
    }

    @Test
    void callHall_whenOneIdleCar_departsTowardCall() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber three = new FloorNumber("3");

        controller.handleHallCall(three, DirectionIndicator.UP);

        assertThat(building.findFloor(three).getCallButton().isUpPressed()).isTrue();
        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(car.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(car.getNextStop()).isEqualTo(three);
    }

    @Test
    void callHall_whenTwoIdleCars_assignsNearest() {
        Building building = new Building(10, 2);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car1 = building.findElevator(1);
        Elevator car2 = building.findElevator(2);
        FloorNumber nine = new FloorNumber("9");

        car2.setCurrentFloor(new FloorNumber("8"));

        controller.handleHallCall(nine, DirectionIndicator.UP);

        assertThat(car2.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(car2.getNextStop()).isEqualTo(nine);
        assertThat(car1.getStatus()).isEqualTo(ElevatorStatus.IDLE);
        assertThat(car1.getStops()).isEmpty();
    }

    @Test
    void callHall_whenCarIsEnRouteSameDirection_prefersItOverNearerIdle() {
        Building building = new Building(10, 2);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator nearerIdle = building.findElevator(1);
        Elevator enRoute = building.findElevator(2);
        FloorNumber five = new FloorNumber("5");
        FloorNumber ten = new FloorNumber("10");

        nearerIdle.setCurrentFloor(new FloorNumber("4"));
        controller.pressCabinButton(enRoute.getId(), ten);

        controller.handleHallCall(five, DirectionIndicator.UP);

        assertThat(enRoute.getStops()).containsExactly(five, ten);
        assertThat(enRoute.getNextStop()).isEqualTo(five);
        assertThat(nearerIdle.getStatus()).isEqualTo(ElevatorStatus.IDLE);
        assertThat(nearerIdle.getStops()).isEmpty();
    }

    @Test
    void callHall_whenNoCarCanTakeIt_leavesCallLit() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber one = new FloorNumber("1");
        FloorNumber eight = new FloorNumber("8");
        FloorNumber five = new FloorNumber("5");

        car.setCurrentFloor(eight);
        controller.pressCabinButton(car.getId(), one);

        controller.handleHallCall(five, DirectionIndicator.UP);

        assertThat(building.findFloor(five).getCallButton().isUpPressed()).isTrue();
        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(car.getTravelDirection()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(car.getStops()).containsExactly(one);
    }

    @Test
    void callHall_whenTwoCarsEnRoute_assignsNearer() {
        Building building = new Building(10, 2);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator farther = building.findElevator(1);
        Elevator nearer = building.findElevator(2);
        FloorNumber ten = new FloorNumber("10");
        FloorNumber six = new FloorNumber("6");

        farther.setCurrentFloor(new FloorNumber("2"));
        nearer.setCurrentFloor(new FloorNumber("4"));
        controller.pressCabinButton(farther.getId(), ten);
        controller.pressCabinButton(nearer.getId(), ten);

        controller.handleHallCall(six, DirectionIndicator.UP);

        assertThat(nearer.getStops()).containsExactly(six, ten);
        assertThat(farther.getStops()).containsExactly(ten);
    }

    @Test
    void callHall_whenCarBecomesIdle_picksUpCallThatWasWaiting() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber one = new FloorNumber("1");
        FloorNumber two = new FloorNumber("2");
        FloorNumber five = new FloorNumber("5");

        car.setCurrentFloor(two);
        controller.pressCabinButton(car.getId(), one);
        controller.handleHallCall(five, DirectionIndicator.UP);

        scheduler.tickFloorAdvance();
        scheduler.tickDwell();

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(car.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(car.getNextStop()).isEqualTo(five);
    }

    @Test
    void callHall_whenCarBecomesIdle_picksUpNearestWaitingCall() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber nine = new FloorNumber("9");
        FloorNumber ten = new FloorNumber("10");
        FloorNumber two = new FloorNumber("2");
        FloorNumber eight = new FloorNumber("8");

        car.setCurrentFloor(ten);
        controller.pressCabinButton(car.getId(), nine);
        controller.handleHallCall(two, DirectionIndicator.UP);
        controller.handleHallCall(eight, DirectionIndicator.UP);

        scheduler.tickFloorAdvance();
        scheduler.tickDwell();

        assertThat(car.getNextStop()).isEqualTo(eight);
    }

    @Test
    void callHall_downCallApproachedFromBelow_staysIdleAfterDwell() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber five = new FloorNumber("5");

        controller.handleHallCall(five, DirectionIndicator.DOWN);
        for (int step = 0; step < 4; step++) {
            scheduler.tickFloorAdvance();
        }
        scheduler.tickDwell();
        scheduler.tickFloorAdvance();

        assertThat(car.getCurrentFloor()).isEqualTo(five);
        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.IDLE);
        assertThat(building.findFloor(five).getCallButton().isDownPressed()).isFalse();
        assertThat(building.findFloor(five).getDirectionIndicator()).isEqualTo(DirectionIndicator.OFF);
    }

    @Test
    void pressCabinButton_behindMovingCar_lightsLampAndLeavesStopList() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber five = new FloorNumber("5");
        FloorNumber two = new FloorNumber("2");

        controller.pressCabinButton(car.getId(), five);
        car.setCurrentFloor(new FloorNumber("4"));

        controller.pressCabinButton(car.getId(), two);

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(car.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(car.getStops()).containsExactly(five);
        assertThat(car.getButtonPanel().isButtonPressed(two)).isTrue();
    }

    @Test
    void cabinLampBehind_afterDwell_returnsAndThenGoesIdle() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber two = new FloorNumber("2");
        FloorNumber five = new FloorNumber("5");

        controller.pressCabinButton(car.getId(), five);
        scheduler.tickFloorAdvance();
        scheduler.tickFloorAdvance();
        controller.pressCabinButton(car.getId(), two);
        scheduler.tickFloorAdvance();
        scheduler.tickFloorAdvance();

        assertThat(car.getCurrentFloor()).isEqualTo(five);
        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.STOPPED);
        assertThat(car.getTravelDirection()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(car.getNextStop()).isEqualTo(two);
        assertThat(car.getButtonPanel().isButtonPressed(two)).isTrue();

        scheduler.tickDwell();

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(car.getDoorStatus()).isEqualTo(DoorStatus.DOORS_SHUT);
        assertThat(car.getNextStop()).isEqualTo(two);

        scheduler.tickFloorAdvance();
        scheduler.tickFloorAdvance();
        scheduler.tickFloorAdvance();

        assertThat(car.getCurrentFloor()).isEqualTo(two);
        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.STOPPED);
        assertThat(car.getButtonPanel().isButtonPressed(two)).isFalse();

        scheduler.tickDwell();

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.IDLE);
        assertThat(car.getTravelDirection()).isEqualTo(DirectionIndicator.OFF);
        assertThat(building.findFloor(two).getDirectionIndicator()).isEqualTo(DirectionIndicator.OFF);
    }

    @Test
    void callHall_upOnTopFloor_throwsAndLeavesCarsIdle() {
        Building building = new Building(4, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber top = new FloorNumber("4");

        assertThatThrownBy(() -> controller.handleHallCall(top, DirectionIndicator.UP))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("UP");

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.IDLE);
        assertThat(car.getStops()).isEmpty();
        assertThat(building.findFloor(top).getCallButton().isUpPressed()).isFalse();
    }

    @Test
    void callHall_downOnBottomFloor_throwsWithoutOpeningIdleCarDoors() {
        Building building = new Building(4, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber bottom = new FloorNumber("1");

        assertThatThrownBy(() -> controller.handleHallCall(bottom, DirectionIndicator.DOWN))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("DOWN");

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.IDLE);
        assertThat(car.getDoorStatus()).isEqualTo(DoorStatus.DOORS_SHUT);
        assertThat(building.findFloor(bottom).getDirectionIndicator()).isEqualTo(DirectionIndicator.OFF);
    }

    @Test
    void arrivingAtTopAndBottomFloors_opensDoorsAndGoesIdleCleanly() {
        Building building = new Building(3, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber bottom = new FloorNumber("1");
        FloorNumber top = new FloorNumber("3");

        controller.pressCabinButton(car.getId(), top);
        scheduler.tickFloorAdvance();
        scheduler.tickFloorAdvance();

        assertThat(car.getCurrentFloor()).isEqualTo(top);
        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.STOPPED);
        assertThat(car.getDoorStatus()).isEqualTo(DoorStatus.DOORS_OPEN);

        scheduler.tickDwell();
        controller.pressCabinButton(car.getId(), bottom);
        scheduler.tickFloorAdvance();
        scheduler.tickFloorAdvance();

        assertThat(car.getCurrentFloor()).isEqualTo(bottom);
        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.STOPPED);
        assertThat(car.getDoorStatus()).isEqualTo(DoorStatus.DOORS_OPEN);

        scheduler.tickDwell();
        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.IDLE);
    }
}
