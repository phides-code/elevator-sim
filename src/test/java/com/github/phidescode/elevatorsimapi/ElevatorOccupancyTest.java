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
    void toTerminalLines_whenEmpty_singleLineWithNone() {
        FloorNumber floorOne = new FloorNumber("1");
        ButtonPanel panel = new ButtonPanel(List.of(floorOne));
        Elevator elevator = new Elevator(1, panel, floorOne);
        List<String> lines = elevator.toTerminalLines();
        assertThat(lines).hasSize(1);
        assertThat(lines.getFirst()).contains("none");
        assertThat(lines.getFirst()).endsWith("│");
    }

    @Test
    void toTerminalLines_whenMultiplePeople_onePersonPerLine() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber two = new FloorNumber("2");
        FloorNumber seven = new FloorNumber("7");
        FloorNumber three = new FloorNumber("3");
        ButtonPanel panel = new ButtonPanel(List.of(one));
        Elevator elevator = new Elevator(1, panel, one);

        elevator.addPerson(new Person("Alice", two, seven, new FloorLocation(two)));
        elevator.addPerson(new Person("Bob", two, three, new FloorLocation(two)));

        List<String> lines = elevator.toTerminalLines();

        assertThat(lines).hasSize(2);
        assertThat(lines.getFirst()).contains("Alice→7");
        assertThat(lines.getFirst()).contains("1"); // elevator id / current floor on first line
        assertThat(lines.get(1)).contains("Bob→3");
        assertThat(lines.get(1)).doesNotContain("Alice→7");
        // continuation: leading columns blank (spaces between pipes), still ends with │
        assertThat(lines.get(1)).startsWith("│");
        assertThat(lines.get(1)).endsWith("│");
    }
}
