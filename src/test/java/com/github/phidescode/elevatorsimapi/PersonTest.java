package com.github.phidescode.elevatorsimapi;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

public class PersonTest {

    @Test
    void whenCreatedOnAFloor_personRemembersTripAndLocation() {
        FloorNumber start = new FloorNumber("2");
        FloorNumber destination = new FloorNumber("7");
        Location location = new FloorLocation(start);

        Person person = new Person("Alice", start, destination, location);

        assertThat(person.getName()).isEqualTo("Alice");
        assertThat(person.getStartFloor()).isEqualTo(start);
        assertThat(person.getDestinationFloor()).isEqualTo(destination);
        assertThat(person.getLocation()).isEqualTo(location);
    }
}
