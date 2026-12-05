package com.github.phidescode.elevatorsimapi;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

public class BuildingSnapshotTest {
    @Test
    void snapshot_floorsComeBackTopDown() {
        Building building = new Building(3, 1);

        BuildingSnapshot snapshot = BuildingSnapshot.of(building);

        assertThat(snapshot.floors())
                .extracting(FloorSnapshot::number)
                .containsExactly("3", "2", "1");
    }

    @Test
    void snapshot_carShowsFloorDoorsDirectionAndNextStop() {
        Building building = new Building(5, 1);
        Elevator car = building.getElevators().get(0);
        car.setCurrentFloor(new FloorNumber("2"));
        car.setDoorStatus(DoorStatus.DOORS_OPEN);
        car.requestStop(new FloorNumber("5"));

        CarSnapshot shot = BuildingSnapshot.of(building).cars().get(0);

        assertThat(shot.floor()).isEqualTo("2");
        assertThat(shot.doors()).isEqualTo(DoorStatus.DOORS_OPEN);
        assertThat(shot.direction()).isEqualTo(DirectionIndicator.UP);
        assertThat(shot.nextStop()).isEqualTo("5");
    }

    @Test
    void snapshot_carWithNoNextStop_leavesItNull() {
        Building building = new Building(3, 1);

        assertThat(BuildingSnapshot.of(building).cars().get(0).nextStop()).isNull();
    }

    @Test
    void snapshot_listsEachCarOnItsOwnFloor() {
        Building building = new Building(4, 2);
        building.getElevators().get(1).setCurrentFloor(new FloorNumber("4"));

        assertThat(BuildingSnapshot.of(building).cars())
                .extracting(CarSnapshot::floor)
                .containsExactly("1", "4");
    }

    @Test
    void snapshot_showsPeopleAsDataWithoutEscapeCodes() {
        Building building = new Building(7, 1);
        FloorNumber three = new FloorNumber("3");
        FloorNumber seven = new FloorNumber("7");
        building.addPerson(three, seven, "Alice");
        building.getFloors().stream()
                .filter(floor -> floor.getFloorNumber().equals(three))
                .findFirst().orElseThrow()
                .getPeople().get(0)
                .markArrived();

        Elevator car = building.getElevators().get(0);
        car.addPerson(new Person("Bob", three, seven, new ElevatorLocation(car.getId())));

        BuildingSnapshot snapshot = BuildingSnapshot.of(building);

        FloorSnapshot floor3 = snapshot.floors().stream()
                .filter(floor -> floor.number().equals("3"))
                .findFirst().orElseThrow();
        assertThat(floor3.people())
                .containsExactly(new PersonSnapshot("Alice", "7", true));
        assertThat(snapshot.cars().get(0).people())
                .containsExactly(new PersonSnapshot("Bob", "7", false));
        assertThat(snapshot.toString()).doesNotContain("\u001B");
    }

    @Test
    void snapshot_showsLitHallAndCabinButtonsOnSpecificCar() {
        Building building = new Building(7, 2);
        FloorNumber three = new FloorNumber("3");
        FloorNumber seven = new FloorNumber("7");
        building.findFloor(three).getCallButton().setUpPressed(true);
        building.findElevator(2).getButtonPanel().pressButton(seven);

        BuildingSnapshot snapshot = BuildingSnapshot.of(building);

        FloorSnapshot floor3 = snapshot.floors().stream()
                .filter(floor -> floor.number().equals("3"))
                .findFirst().orElseThrow();
        assertThat(floor3.upPressed()).isTrue();
        assertThat(floor3.downPressed()).isFalse();

        CarSnapshot car2 = snapshot.cars().stream()
                .filter(car -> car.id() == 2)
                .findFirst().orElseThrow();
        assertThat(car2.cabinButtons()).containsExactly("7");

        CarSnapshot car1 = snapshot.cars().stream()
                .filter(car -> car.id() == 1)
                .findFirst().orElseThrow();
        assertThat(car1.cabinButtons()).isEmpty();
    }

    @Test
    void snapshot_carShowsOperationalStatus() {
        Building building = new Building(5, 1);
        Elevator car = building.findElevator(1);

        assertThat(BuildingSnapshot.of(building).cars().getFirst().status())
                .isEqualTo(ElevatorStatus.IDLE);

        car.requestStop(new FloorNumber("3"));
        car.depart(building.findFloor(new FloorNumber("1")));
        assertThat(BuildingSnapshot.of(building).cars().getFirst().status())
                .isEqualTo(ElevatorStatus.MOVING);

        car.setCurrentFloor(new FloorNumber("3"));
        car.arrive(building.findFloor(new FloorNumber("3")));
        assertThat(BuildingSnapshot.of(building).cars().getFirst().status())
                .isEqualTo(ElevatorStatus.STOPPED);
    }

    @Test
    void snapshot_includesDeliveredCountAndSpawnerState() {
        Building building = new Building(5, 1);
        building.recordDelivered(3);

        BuildingSnapshot defaultShot = BuildingSnapshot.of(building);
        assertThat(defaultShot.deliveredCount()).isEqualTo(3);
        assertThat(defaultShot.spawning()).isFalse();
        assertThat(defaultShot.maxActiveRiders()).isZero();

        BuildingSnapshot liveShot = BuildingSnapshot.of(building, true, 6);
        assertThat(liveShot.deliveredCount()).isEqualTo(3);
        assertThat(liveShot.spawning()).isTrue();
        assertThat(liveShot.maxActiveRiders()).isEqualTo(6);
    }

    @Test
    void snapshot_exposesHallButtonCapabilitiesPerFloor() {
        Building building = new Building(3, 1);

        List<FloorSnapshot> floors = BuildingSnapshot.of(building).floors();

        assertThat(floors.get(0).number()).isEqualTo("3");
        assertThat(floors.get(0).hasUp()).isFalse();
        assertThat(floors.get(0).hasDown()).isTrue();

        assertThat(floors.get(1).number()).isEqualTo("2");
        assertThat(floors.get(1).hasUp()).isTrue();
        assertThat(floors.get(1).hasDown()).isTrue();

        assertThat(floors.get(2).number()).isEqualTo("1");
        assertThat(floors.get(2).hasUp()).isTrue();
        assertThat(floors.get(2).hasDown()).isFalse();
    }
}
