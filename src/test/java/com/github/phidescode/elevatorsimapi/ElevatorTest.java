package com.github.phidescode.elevatorsimapi;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class ElevatorTest {

    @Test
    void whenElevatorIsCreated_itHasCorrectInitialState() {
        // given
        FloorNumber startingFloor = new FloorNumber("1");
        ButtonPanel panel = new ButtonPanel(Collections.singletonList(startingFloor));

        // when
        Elevator elevator = new Elevator(1, panel, startingFloor);

        // then
        assertThat(elevator.getId()).isEqualTo(1);
        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.IDLE);
        assertThat(elevator.getDoorStatus()).isEqualTo(DoorStatus.DOORS_SHUT);
        assertThat(elevator.getCurrentFloor()).isEqualTo(startingFloor);
        assertThat(elevator.getDestinationFloor()).isNull();
        assertThat(elevator.getButtonPanel()).isEqualTo(panel);
    }
}
