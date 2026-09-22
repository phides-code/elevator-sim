package com.github.phidescode.elevatorsimapi;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

public class ElevatorOccupancyTest {

    @Test
    void whenPersonIsAdded_elevatorListsThemAndUpdatesLocation() {
        FloorNumber floorOne = new FloorNumber("1");
        FloorNumber floorSeven = new FloorNumber("7");
        ButtonPanel panel = new ButtonPanel(List.of(floorOne, floorSeven));
        Elevator elevator = new Elevator(1, panel, floorOne);

        Person person = new Person("Alice", floorOne, floorSeven, new FloorLocation(floorOne));

        elevator.addPerson(person);

        assertThat(elevator.getPeople()).containsExactly(person);
        assertThat(person.getLocation()).isEqualTo(new ElevatorLocation(1));
    }

    @Test
    void peopleSummary_includesRidersTripLabels() {
        FloorNumber floorOne = new FloorNumber("1");
        FloorNumber floorSeven = new FloorNumber("7");
        ButtonPanel panel = new ButtonPanel(List.of(floorOne, floorSeven));
        Elevator elevator = new Elevator(1, panel, floorOne);
        elevator.addPerson(new Person("Alice", floorOne, floorSeven, new FloorLocation(floorOne)));

        assertThat(Person.summarize(elevator.getPeople())).isEqualTo("Alice→7");
    }
}
