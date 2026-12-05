package com.github.phidescode.elevatorsimapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;

class CallButtonTest {

    @Test
    void defaultCallButton_hasBothDirectionsUnpressed() {
        CallButton button = new CallButton();

        assertThat(button.hasUp()).isTrue();
        assertThat(button.hasDown()).isTrue();
        assertThat(button.isUpPressed()).isFalse();
        assertThat(button.isDownPressed()).isFalse();
    }

    @Test
    void whenUpIsAbsent_pressingUpThrows_andClearingIsNoOp() {
        CallButton topFloorButton = new CallButton(false, true);

        assertThat(topFloorButton.hasUp()).isFalse();
        assertThat(topFloorButton.hasDown()).isTrue();

        assertThatThrownBy(() -> topFloorButton.setUpPressed(true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("UP");

        topFloorButton.setUpPressed(false);
        assertThat(topFloorButton.isUpPressed()).isFalse();
    }

    @Test
    void whenDownIsAbsent_pressingDownThrows_andClearingIsNoOp() {
        CallButton bottomFloorButton = new CallButton(true, false);

        assertThat(bottomFloorButton.hasUp()).isTrue();
        assertThat(bottomFloorButton.hasDown()).isFalse();

        assertThatThrownBy(() -> bottomFloorButton.setDownPressed(true))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("DOWN");

        bottomFloorButton.setDownPressed(false);
        assertThat(bottomFloorButton.isDownPressed()).isFalse();
    }
}