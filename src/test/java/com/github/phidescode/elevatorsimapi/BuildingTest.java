package com.github.phidescode.elevatorsimapi;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
    void whenBuildingIsCreated_elevatorsStartOnFirstFloor() {
        // when
        Building building = new Building(10, 3);
        FloorNumber firstFloor = new FloorNumber("1");

        // then
        assertThat(building.getElevators()).allSatisfy(elevator -> {
            assertThat(elevator.getCurrentFloor()).isEqualTo(firstFloor);
        });
    }

    @Test
    void whenBuildingIsCreatedWithLessThanTwoFloors_itThrowsException() {
        // when & then
        assertThrows(IllegalArgumentException.class, () -> new Building(1, 5));
    }

    @Test
    void getFloors_returnsUnmodifiableList() {
        // given
        Building building = new Building(5, 2);

        // when & then
        assertThrows(UnsupportedOperationException.class, () -> {
            building.getFloors().add(new Floor(new FloorNumber("6")));
        });
    }

    @Test
    void getElevators_returnsUnmodifiableList() {
        // given
        Building building = new Building(5, 2);

        // when & then
        assertThrows(UnsupportedOperationException.class, () -> {
            building.getElevators().add(null);
        });
    }
}