package com.github.phidescode.elevatorsimapi;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class ElevatorStopListTest {

    @Test
    void requestStop_whenIdle_setsDirectionAndNextStop() {
        FloorNumber lowestFloor = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        ButtonPanel panel = new ButtonPanel(List.of(lowestFloor, five));
        Elevator elevator = new Elevator(1, panel);

        elevator.requestStop(five);

        assertThat(elevator.getCurrentFloor()).isEqualTo(lowestFloor);
        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(elevator.getNextStop()).isEqualTo(five);
        assertThat(elevator.getStops()).containsExactly(five);
    }

    @Test
    void requestStop_whenIdleOnSameFloor_doesNothing() {
        FloorNumber lowestFloor = new FloorNumber("1");
        ButtonPanel panel = new ButtonPanel(List.of(lowestFloor));
        Elevator elevator = new Elevator(1, panel);

        elevator.requestStop(lowestFloor);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.OFF);
        assertThat(elevator.getNextStop()).isNull();
        assertThat(elevator.getStops()).isEmpty();
    }

    @Test
    void requestStop_whenMovingDown_insertsOnPathBeforeFinalStop() {
        FloorNumber ten = new FloorNumber("10");
        FloorNumber three = new FloorNumber("3");
        FloorNumber one = new FloorNumber("1");
        ButtonPanel panel = new ButtonPanel(List.of(one, three, ten));
        Elevator elevator = new Elevator(1, panel);
        elevator.setCurrentFloor(ten);

        elevator.requestStop(one);
        elevator.setStatus(ElevatorStatus.MOVING);

        elevator.requestStop(three);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(elevator.getStops()).containsExactly(three, one);
        assertThat(elevator.getNextStop()).isEqualTo(three);
    }

    @Test
    void requestStop_whenMovingUp_insertsOnPathBeforeFinalStop() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        FloorNumber ten = new FloorNumber("10");
        ButtonPanel panel = new ButtonPanel(List.of(one, five, ten));
        Elevator elevator = new Elevator(1, panel);

        elevator.requestStop(ten);
        elevator.setStatus(ElevatorStatus.MOVING);

        elevator.requestStop(five);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(elevator.getStops()).containsExactly(five, ten);
        assertThat(elevator.getNextStop()).isEqualTo(five);
    }

    @Test
    void requestStop_whenMovingDown_ignoreStopNotOnPath() {
        FloorNumber ten = new FloorNumber("10");
        FloorNumber five = new FloorNumber("5");
        FloorNumber one = new FloorNumber("1");
        ButtonPanel panel = new ButtonPanel(List.of(one, five, ten));
        Elevator elevator = new Elevator(1, panel);
        elevator.setCurrentFloor(five);

        elevator.requestStop(one);
        elevator.setStatus(ElevatorStatus.MOVING);

        elevator.requestStop(ten);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(elevator.getStops()).containsExactly(one);
        assertThat(elevator.getNextStop()).isEqualTo(one);
    }
}
