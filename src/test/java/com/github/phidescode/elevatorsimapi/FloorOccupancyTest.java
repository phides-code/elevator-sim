package com.github.phidescode.elevatorsimapi;

import java.util.List;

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
                new FloorLocation(floorTwo));

        floor.addPerson(person);

        assertThat(floor.getPeople()).containsExactly(person);
        assertThat(person.getLocation()).isEqualTo(new FloorLocation(floorTwo));
    }

    @Test
    void toTerminalLines_whenEmpty_singleLineWithNone() {
        Floor floor = new Floor(new FloorNumber("2"));

        List<String> lines = floor.toTerminalLines();

        assertThat(lines).hasSize(1);
        assertThat(lines.getFirst()).contains("none");
        assertThat(lines.getFirst()).endsWith("│");
    }

    @Test
    void toTerminalLines_whenMultiplePeople_onePersonPerLine() {
        FloorNumber two = new FloorNumber("2");
        FloorNumber seven = new FloorNumber("7");
        FloorNumber three = new FloorNumber("3");
        Floor floor = new Floor(two);
        floor.addPerson(new Person("Alice", two, seven, new FloorLocation(two)));
        floor.addPerson(new Person("Bob", two, three, new FloorLocation(two)));

        List<String> lines = floor.toTerminalLines();

        assertThat(lines).hasSize(2);
        assertThat(lines.getFirst()).contains("Alice→7");
        assertThat(lines.getFirst()).contains("2"); // floor column on first line
        assertThat(lines.get(1)).contains("Bob→3");
        assertThat(lines.get(1)).doesNotContain("Alice→7");
        // continuation: leading columns blank (spaces between pipes), still ends with │
        assertThat(lines.get(1)).startsWith("│");
        assertThat(lines.get(1)).endsWith("│");
    }

    @Test
    void toTerminalLines_rendersDashForAbsentCallButtons() {
        Floor topFloor = new Floor(new FloorNumber("6"), false, true);
        Floor bottomFloor = new Floor(new FloorNumber("1"), true, false);

        assertThat(topFloor.toTerminalLines().getFirst())
                .startsWith("│ 6   │ -      │ o      │");
        assertThat(bottomFloor.toTerminalLines().getFirst())
                .startsWith("│ 1   │ o      │ -      │");
    }
}
