package com.github.phidescode.elevatorsimapi;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class ButtonPanelTest {

    private ButtonPanel buttonPanel;
    private List<FloorNumber> floorNumbers;
    private final FloorNumber floor5 = new FloorNumber("5");
    private final FloorNumber floor10 = new FloorNumber("10");

    @BeforeEach
    void setUp() {
        floorNumbers = IntStream.rangeClosed(1, 15)
                .mapToObj(i -> new FloorNumber(String.valueOf(i)))
                .collect(Collectors.toList());
        buttonPanel = new ButtonPanel(floorNumbers);
    }

    @Test
    void whenPanelIsCreated_allButtonsAreOff() {
        assertThat(buttonPanel.getPressedFloors()).isEmpty();
        assertThat(buttonPanel.isButtonPressed(floor5)).isFalse();
    }

    @Test
    void whenButtonIsPressed_itBecomesLit() {
        // when
        buttonPanel.pressButton(floor5);

        // then
        assertThat(buttonPanel.isButtonPressed(floor5)).isTrue();
        assertThat(buttonPanel.isButtonPressed(floor10)).isFalse();
    }

    @Test
    void whenButtonIsCleared_itBecomesOff() {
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
        // when
        buttonPanel.pressButton(floor5);
        buttonPanel.pressButton(floor10);

        // then
        assertThat(buttonPanel.getPressedFloors()).containsExactlyInAnyOrder(floor5, floor10);
    }
}