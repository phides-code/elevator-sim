package com.github.phidescode.elevatorsimapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

class BuildingTest {

    @Test
    void whenBuildingIsCreated_itHasCorrectNumberOfFloorsAndElevators() {
        // when
        Building building = new Building(10, 3);

        // then
        assertThat(building.getFloors()).hasSize(10);
        assertThat(building.getElevators()).hasSize(3);
    }

    @Test
    void whenBuildingIsCreated_elevatorsStartOnLowestFloor() {
        // when
        Building building = new Building(10, 3);
        FloorNumber lowestFloor = new FloorNumber("1");

        // then
        assertThat(building.getFloors().getFirst().getFloorNumber()).isEqualTo(lowestFloor);
        assertThat(building.getElevators()).allSatisfy(elevator -> {
            assertThat(elevator.getCurrentFloor()).isEqualTo(lowestFloor);
        });
    }

    @Test
    void whenBuildingIsCreatedWithLessThanTwoFloors_itThrowsException() {
        // when & then
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> new Building(1, 5));
        assertThat(exception.getMessage()).isEqualTo("Building must have at least 2 floors.");
    }

    @Test
    void getFloors_returnsUnmodifiableList() {
        // given
        Building building = new Building(5, 2);

        // when & then
        UnsupportedOperationException exception = assertThrows(UnsupportedOperationException.class, () -> {
            building.getFloors().add(new Floor(new FloorNumber("6")));
        });
        assertThat(exception).isNotNull();
    }

    @Test
    void getElevators_returnsUnmodifiableList() {
        // given
        Building building = new Building(5, 2);

        // when & then
        UnsupportedOperationException exception = assertThrows(UnsupportedOperationException.class, () -> {
            building.getElevators().add(null);
        });
        assertThat(exception).isNotNull();
    }

    @Test
    void addPerson_placesPersonOnStartFloor() {
        Building building = new Building(10, 3);
        FloorNumber start = new FloorNumber("2");
        FloorNumber destination = new FloorNumber("7");

        building.addPerson(start, destination, "Alice");

        Floor floorTwo = building.getFloors().stream()
                .filter(f -> f.getFloorNumber().equals(start))
                .findFirst()
                .orElseThrow();

        assertThat(floorTwo.getPeople()).hasSize(1);

        Person person = floorTwo.getPeople().getFirst();
        assertThat(person.getName()).isEqualTo("Alice");
        assertThat(person.getStartFloor()).isEqualTo(start);
        assertThat(person.getDestinationFloor()).isEqualTo(destination);
        assertThat(person.getLocation()).isEqualTo(new FloorLocation(start));
    }

    @Test
    void addPerson_whenStartEqualsDestination_throws() {
        Building building = new Building(10, 3);
        FloorNumber floor = new FloorNumber("2");

        assertThatThrownBy(() -> building.addPerson(floor, floor, "Alice"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("destination");
    }

    @Test
    void addPerson_whenFloorDoesNotExist_throws() {
        Building building = new Building(10, 3);

        assertThatThrownBy(() -> building.addPerson(
                new FloorNumber("2"),
                new FloorNumber("99"),
                "Alice"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("99");
    }

    @Test
    void addPerson_whenBuildingIsFull_throws() {
        Building building = new Building(3, 1);
        FloorNumber start = new FloorNumber("1");
        FloorNumber destination = new FloorNumber("3");
        for (int i = 0; i < Building.MAX_ACTIVE_RIDERS; i++) {
            building.addPerson(start, destination, "Rider" + i);
        }

        assertThatThrownBy(() -> building.addPerson(start, destination, "Overflow"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("full");
    }

    @Test
    void addPerson_whenNameTooLong_throws() {
        Building building = new Building(3, 1);
        String longName = "a".repeat(Building.MAX_NAME_LENGTH + 1);

        assertThatThrownBy(() -> building.addPerson(
                new FloorNumber("1"),
                new FloorNumber("3"),
                longName))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void findFloor_returnsMatchingFloor() {
        Building building = new Building(10, 1);

        Floor floor = building.findFloor(new FloorNumber("7"));

        assertThat(floor.getFloorNumber()).isEqualTo(new FloorNumber("7"));
    }

    @Test
    void findFloor_whenFloorDoesNotExist_throws() {
        Building building = new Building(10, 1);

        assertThatThrownBy(() -> building.findFloor(new FloorNumber("99")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Floor 99");
    }

    @Test
    void findElevator_returnsMatchingElevator() {
        Building building = new Building(10, 3);

        Elevator elevator = building.findElevator(2);

        assertThat(elevator.getId()).isEqualTo(2);
    }

    @Test
    void findElevator_whenElevatorDoesNotExist_throws() {
        Building building = new Building(10, 3);

        assertThatThrownBy(() -> building.findElevator(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Elevator 0");
    }

    @Test
    void whenBuildingIsCreated_terminalFloorsOmitOutOfBoundsCallButtons() {
        Building building = new Building(4, 1);

        CallButton bottom = building.findFloor(new FloorNumber("1")).getCallButton();
        CallButton middle2 = building.findFloor(new FloorNumber("2")).getCallButton();
        CallButton middle3 = building.findFloor(new FloorNumber("3")).getCallButton();
        CallButton top = building.findFloor(new FloorNumber("4")).getCallButton();

        assertThat(bottom.hasUp()).isTrue();
        assertThat(bottom.hasDown()).isFalse();

        assertThat(middle2.hasUp()).isTrue();
        assertThat(middle2.hasDown()).isTrue();
        assertThat(middle3.hasUp()).isTrue();
        assertThat(middle3.hasDown()).isTrue();

        assertThat(top.hasUp()).isFalse();
        assertThat(top.hasDown()).isTrue();
    }

    @Test
    void whenTwoFloorBuildingIsCreated_eachFloorHasOnlyItsValidDirection() {
        Building building = new Building(2, 1);

        CallButton bottom = building.findFloor(new FloorNumber("1")).getCallButton();
        CallButton top = building.findFloor(new FloorNumber("2")).getCallButton();

        assertThat(bottom.hasUp()).isTrue();
        assertThat(bottom.hasDown()).isFalse();
        assertThat(top.hasUp()).isFalse();
        assertThat(top.hasDown()).isTrue();
    }
}
