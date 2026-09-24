package com.github.phidescode.elevatorsimapi;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class PersonTest {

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

    @Test
    void tripLabels_whenEmpty_containsNone() {
        assertThat(Person.tripLabels(List.of()))
                .containsExactly("none");
    }

    @Test
    void tripLabels_whenPeoplePresent_oneLabelPerPerson() {
        FloorNumber start = new FloorNumber("2");
        FloorNumber seven = new FloorNumber("7");
        FloorNumber three = new FloorNumber("3");

        Person alice = new Person("Alice", start, seven, new FloorLocation(start));
        Person bob = new Person("Bob", start, three, new FloorLocation(start));

        assertThat(Person.tripLabels(List.of(alice, bob)))
                .containsExactly("Alice→7", "Bob→3");
    }
}
