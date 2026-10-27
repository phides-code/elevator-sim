package com.github.phidescode.elevatorsimapi;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class ElevatorMovementTest {
    @Test
    void depart_whenHasNextStop_setsMovingAndShutsDoors() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));
        Floor departureFloor = new Floor(one);

        elevator.requestStop(five); // UP, next stop 5; still IDLE, doors whatever default is
        elevator.depart(departureFloor);

        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(elevator.getDoorStatus()).isEqualTo(DoorStatus.DOORS_SHUT);
        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(elevator.getNextStop()).isEqualTo(five);
    }

    @Test
    void depart_clearsMatchingHallCallAndTurnsIndicatorOff() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Floor departureFloor = new Floor(one);
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));

        departureFloor.getCallButton().setUpPressed(true);
        departureFloor.getCallButton().setDownPressed(true);
        departureFloor.setDirectionIndicator(DirectionIndicator.UP);

        elevator.requestStop(five); // travel UP

        elevator.depart(departureFloor);

        assertThat(departureFloor.getCallButton().isUpPressed()).isFalse();
        assertThat(departureFloor.getCallButton().isDownPressed()).isTrue(); // leave the other alone
        assertThat(departureFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.OFF);
    }

    @Test
    void arrive_atNextStop_setsStoppedAndOpensDoors() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));
        Floor departureFloor = new Floor(one);
        Floor arrivalFloor = new Floor(five);

        elevator.requestStop(five);
        elevator.depart(departureFloor);
        elevator.setCurrentFloor(five);
        elevator.arrive(arrivalFloor);

        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.STOPPED);
        assertThat(elevator.getDoorStatus()).isEqualTo(DoorStatus.DOORS_OPEN);
        assertThat(elevator.getCurrentFloor()).isEqualTo(five);
    }

    @Test
    void arrive_atNextStop_clearsCabinButtonAndRemovesStop() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));
        Floor departureFloor = new Floor(one);
        Floor arrivalFloor = new Floor(five);

        elevator.getButtonPanel().pressButton(five);
        elevator.requestStop(five);
        elevator.depart(departureFloor);
        elevator.setCurrentFloor(five);
        elevator.arrive(arrivalFloor);

        assertThat(elevator.getButtonPanel().isButtonPressed(five)).isFalse();
        assertThat(elevator.getStops()).isEmpty();
        assertThat(elevator.getNextStop()).isNull();
    }

    @Test
    void arrive_setsFloorDirectionIndicatorToElevatorTravelDirection() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));
        Floor departureFloor = new Floor(one);
        Floor arrivalFloor = new Floor(five);

        elevator.requestStop(five);
        elevator.depart(departureFloor);
        elevator.setCurrentFloor(five);
        elevator.arrive(arrivalFloor);

        assertThat(arrivalFloor.getDirectionIndicator())
                .isEqualTo(DirectionIndicator.UP);
    }

    @Test
    void advanceOneFloor_whenMovingUp_movesCurrentFloorTowardNextStop() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber two = new FloorNumber("2");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, two, five)));
        Floor departureFloor = new Floor(one);

        elevator.requestStop(five);
        elevator.depart(departureFloor);

        elevator.advanceOneFloor();

        assertThat(elevator.getCurrentFloor()).isEqualTo(two);
        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(elevator.getNextStop()).isEqualTo(five);
    }

    @Test
    void advanceOneFloor_ontoNextStop_thenArriveAtStop() {
        FloorNumber four = new FloorNumber("4");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(four, five)));
        Floor departureFloor = new Floor(four);
        Floor arrivalFloor = new Floor(five);

        elevator.setCurrentFloor(four);
        elevator.requestStop(five);
        elevator.depart(departureFloor);

        elevator.advanceOneFloor();

        assertThat(elevator.getCurrentFloor()).isEqualTo(five);
        assertThat(elevator.getCurrentFloor()).isEqualTo(elevator.getNextStop());
        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.MOVING);

        elevator.arrive(arrivalFloor);

        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.STOPPED);
        assertThat(elevator.getDoorStatus()).isEqualTo(DoorStatus.DOORS_OPEN);
        assertThat(elevator.getStops()).isEmpty();
        assertThat(arrivalFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.UP);
    }

    @Test
    void onDwellElapsed_whenNoMoreStops_goesIdle() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));
        Floor departureFloor = new Floor(one);
        Floor arrivalFloor = new Floor(five);

        elevator.requestStop(five);
        elevator.depart(departureFloor);
        elevator.setCurrentFloor(five);
        elevator.arrive(arrivalFloor);
        // STOPPED, doors open, stops empty, indicator UP

        elevator.onDwellElapsed(arrivalFloor);

        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.IDLE);
        assertThat(elevator.getDoorStatus()).isEqualTo(DoorStatus.DOORS_SHUT);
        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.OFF);
        assertThat(arrivalFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.OFF);
    }

    @Test
    void onDwellElapsed_whenMoreStopsRemain_departsAgain() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber three = new FloorNumber("3");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, three, five)));
        Floor firstFloor = new Floor(one);
        Floor thirdFloor = new Floor(three);

        thirdFloor.getCallButton().setUpPressed(true);
        thirdFloor.getCallButton().setDownPressed(true);

        elevator.requestStop(three);
        elevator.requestStop(five);
        elevator.depart(firstFloor);
        elevator.setCurrentFloor(three);
        elevator.arrive(thirdFloor);

        elevator.onDwellElapsed(thirdFloor);

        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(elevator.getDoorStatus()).isEqualTo(DoorStatus.DOORS_SHUT);
        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(elevator.getNextStop()).isEqualTo(five);
        assertThat(thirdFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.OFF);
        assertThat(thirdFloor.getCallButton().isUpPressed()).isFalse();
        assertThat(thirdFloor.getCallButton().isDownPressed()).isTrue();
    }

    @Test
    void arrive_atEndOfUpTrip_withDownHallCall_showsDownAndClearsButton() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));
        Floor arrivalFloor = new Floor(five);
        arrivalFloor.getCallButton().setDownPressed(true);

        elevator.requestStop(five);
        elevator.setCurrentFloor(five);
        elevator.arrive(arrivalFloor);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(arrivalFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(arrivalFloor.getCallButton().isDownPressed()).isFalse();
        assertThat(elevator.getStops()).isEmpty();
    }
}
