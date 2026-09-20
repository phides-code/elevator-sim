package com.github.phidescode.elevatorsimapi;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

public class FloorOccupancyTest {

    @Test
    void whenPersonIsAdded_floorListsThemAndUpdatesLocation() {
        FloorNumber floorTwo = new FloorNumber("2");
        FloorNumber floorSeven = new FloorNumber("7");
        Floor floor = new Floor(floorTwo);

        Person person = new Person(
                "Alice",
                floorTwo,
                floorSeven,
                new FloorLocation(floorTwo) // fine as a starter; addPerson will own the truth
        );

        floor.addPerson(person);

        assertThat(floor.getPeople()).containsExactly(person);
        assertThat(person.getLocation()).isEqualTo(new FloorLocation(floorTwo));
    }
}
