package com.github.phidescode.elevatorsimapi;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FloorNumberTest {

    @Test
    void whenCreatedWithValidValue_thenObjectIsInstantiated() {
        // when
        FloorNumber floorNumber = new FloorNumber("1");

        // then
        assertThat(floorNumber).isNotNull();
        assertThat(floorNumber.value()).isEqualTo("1");
    }

    @Test
    void whenCreatedWithNullValue_thenThrowsException() {
        // when & then
        assertThatThrownBy(() -> new FloorNumber(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Floor number value cannot be null or blank.");
    }

    @Test
    void whenCreatedWithBlankValue_thenThrowsException() {
        // when & then
        assertThatThrownBy(() -> new FloorNumber("  "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Floor number value cannot be null or blank.");
    }
}
