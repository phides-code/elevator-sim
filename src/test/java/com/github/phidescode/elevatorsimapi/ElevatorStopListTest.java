package com.github.phidescode.elevatorsimapi;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class ElevatorStopListTest {

    @Test
    void requestStop_whenIdle_setsDirectionAndNextStop() {
        // Elevator starts on floor 1 (lowest); request a higher floor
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
}
