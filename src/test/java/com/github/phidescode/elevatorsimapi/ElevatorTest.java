package com.github.phidescode.elevatorsimapi;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class ElevatorTest {

    @Test
    void whenElevatorIsCreated_itHasCorrectInitialState() {
        // given — every car starts on the lowest floor, which is always 1
        FloorNumber lowestFloor = new FloorNumber("1");
        ButtonPanel panel = new ButtonPanel(Collections.singletonList(lowestFloor));

        // when
        Elevator elevator = new Elevator(1, panel);

        // then
        assertThat(elevator.getId()).isEqualTo(1);
        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.IDLE);
        assertThat(elevator.getDoorStatus()).isEqualTo(DoorStatus.DOORS_SHUT);
        assertThat(elevator.getCurrentFloor()).isEqualTo(lowestFloor);
        assertThat(elevator.getNextStop()).isNull();
        assertThat(elevator.getButtonPanel()).isEqualTo(panel);
    }
}
