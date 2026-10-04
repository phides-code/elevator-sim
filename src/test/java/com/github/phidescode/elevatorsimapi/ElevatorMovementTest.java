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
}
