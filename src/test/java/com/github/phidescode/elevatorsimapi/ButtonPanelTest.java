package com.github.phidescode.elevatorsimapi;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class ButtonPanelTest {

    private final List<FloorNumber> floorNumbers = IntStream.rangeClosed(1, 15)
            .mapToObj(i -> new FloorNumber(String.valueOf(i)))
            .collect(Collectors.toList());
    private final FloorNumber floor5 = new FloorNumber("5");
    private final FloorNumber floor10 = new FloorNumber("10");

    private ButtonPanel newButtonPanel() {
        return new ButtonPanel(floorNumbers);
    }

    @Test
    void whenPanelIsCreated_allButtonsAreOff() {
        ButtonPanel buttonPanel = newButtonPanel();

        assertThat(buttonPanel.getPressedFloors()).isEmpty();
        assertThat(buttonPanel.isButtonPressed(floor5)).isFalse();
    }

    @Test
    void whenButtonIsPressed_itBecomesLit() {
        ButtonPanel buttonPanel = newButtonPanel();

        // when
        buttonPanel.pressButton(floor5);

        // then
        assertThat(buttonPanel.isButtonPressed(floor5)).isTrue();
        assertThat(buttonPanel.isButtonPressed(floor10)).isFalse();
    }

    @Test
    void whenButtonIsCleared_itBecomesOff() {
        ButtonPanel buttonPanel = newButtonPanel();

        // given
        buttonPanel.pressButton(floor5);
        assertThat(buttonPanel.isButtonPressed(floor5)).isTrue();

        // when
        buttonPanel.clearButton(floor5);

        // then
        assertThat(buttonPanel.isButtonPressed(floor5)).isFalse();
    }

    @Test
    void getPressedFloors_returnsOnlyLitButtons() {
        ButtonPanel buttonPanel = newButtonPanel();

        // when
        buttonPanel.pressButton(floor5);
        buttonPanel.pressButton(floor10);

        // then
        assertThat(buttonPanel.getPressedFloors()).containsExactlyInAnyOrder(floor5, floor10);
    }
}
