package com.github.phidescode.elevatorsimapi;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            new FloorNumber(null);
        });
        assertThat(exception.getMessage()).isEqualTo("Floor number value cannot be null or blank.");
    }

    @Test
    void whenCreatedWithBlankValue_thenThrowsException() {
        // when & then
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            new FloorNumber("  ");
        });
        assertThat(exception.getMessage()).isEqualTo("Floor number value cannot be null or blank.");
    }
}