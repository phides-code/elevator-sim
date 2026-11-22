package com.github.phidescode.elevatorsimapi;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

public class RiderSpawnerTest {

    @Test
    void spawnOne_placesRiderOnValidFloorWithDifferentDestinationAndNoButtonsLit() {
        Building building = new Building(5, 2);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        NameSource names = new NameSource(List.of("Alice"), new Random(0));
        RiderSpawner spawner = new RiderSpawner(building, scheduler, names, new Random(42), 6);

        spawner.spawnOne();

        List<Person> onFloors = building.getFloors().stream()
                .flatMap(floor -> floor.getPeople().stream())
                .toList();
        assertThat(onFloors).hasSize(1);

        Person rider = onFloors.getFirst();
        assertThat(rider.getName()).isEqualTo("Alice");
        assertThat(rider.getDestinationFloor()).isNotEqualTo(rider.getStartFloor());
        assertThat(rider.getLocation()).isEqualTo(new FloorLocation(rider.getStartFloor()));

        assertThat(building.getFloors())
                .noneMatch(floor -> floor.getCallButton().isUpPressed()
                        || floor.getCallButton().isDownPressed());
        assertThat(building.getElevators())
                .allMatch(car -> car.getButtonPanel().getPressedFloors().isEmpty());
    }

    @Test
    void spawnOne_atMaxActiveRidersAcrossFloorsAndCars_doesNothing() {
        Building building = new Building(5, 1);
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        building.addPerson(one, five, "Alice");
        Elevator car = building.findElevator(1);
        car.addPerson(new Person("Bob", one, five, new ElevatorLocation(car.getId())));

        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        NameSource names = new NameSource(List.of("Carol"), new Random(0));
        RiderSpawner spawner = new RiderSpawner(building, scheduler, names, new Random(42), 2);

        spawner.spawnOne();

        long totalPeople = building.getFloors().stream().mapToLong(f -> f.getPeople().size()).sum()
                + building.getElevators().stream().mapToLong(c -> c.getPeople().size()).sum();
        assertThat(totalPeople).isEqualTo(2);
    }

    @Test
    void spawnOne_ignoresArrivedRidersLingeringOnFloors() {
        Building building = new Building(5, 1);
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Person alice = new Person("Alice", one, five, new FloorLocation(five));
        alice.markArrived();
        building.findFloor(five).addPerson(alice);

        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        NameSource names = new NameSource(List.of("Bob"), new Random(0));
        RiderSpawner spawner = new RiderSpawner(building, scheduler, names, new Random(42), 1);

        spawner.spawnOne();

        List<Person> active = building.getFloors().stream()
                .flatMap(floor -> floor.getPeople().stream())
                .filter(person -> !person.hasArrived())
                .toList();
        assertThat(active).extracting(Person::getName).containsExactly("Bob");
    }

    @Test
    void start_schedulesTicksThatSpawnUpToCap() {
        Building building = new Building(5, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        NameSource names = new NameSource(List.of("Alice", "Bob", "Carol"), new Random(0));
        RiderSpawner spawner = new RiderSpawner(building, scheduler, names, new Random(42), 2);

        assertThat(spawner.isRunning()).isFalse();

        spawner.start();
        assertThat(spawner.isRunning()).isTrue();
        assertThat(countOnFloors(building)).isZero();

        scheduler.tickSpawn();
        assertThat(countOnFloors(building)).isEqualTo(1);

        scheduler.tickSpawn();
        assertThat(countOnFloors(building)).isEqualTo(2);

        scheduler.tickSpawn();
        assertThat(countOnFloors(building)).isEqualTo(2);
    }

    private long countOnFloors(Building building) {
        return building.getFloors().stream()
                .mapToLong(floor -> floor.getPeople().size())
                .sum();
    }

    @Test
    void pause_stopsSpawningAndDoesNotReschedule() {
        Building building = new Building(5, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        NameSource names = new NameSource(List.of("Alice", "Bob"), new Random(0));
        RiderSpawner spawner = new RiderSpawner(building, scheduler, names, new Random(42), 5);

        spawner.start();
        scheduler.tickSpawn();
        assertThat(countOnFloors(building)).isEqualTo(1);

        spawner.pause();
        assertThat(spawner.isRunning()).isFalse();

        scheduler.tickSpawn();
        assertThat(countOnFloors(building)).isEqualTo(1);

        // Resuming later still works because the paused tick cleared tickScheduled
        spawner.start();
        scheduler.tickSpawn();
        assertThat(countOnFloors(building)).isEqualTo(2);
    }

    @Test
    void pauseThenStartBeforePendingTick_doesNotCreateDuplicateTickChain() {
        Building building = new Building(5, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        NameSource names = new NameSource(List.of("Alice", "Bob", "Carol"), new Random(0));
        RiderSpawner spawner = new RiderSpawner(building, scheduler, names, new Random(42), 5);

        spawner.start();
        spawner.pause();
        spawner.start();

        // Only one tick should be queued, so one tickSpawn adds one rider,
        // and calling tickSpawn a second time runs only the rescheduled next tick.
        scheduler.tickSpawn();
        assertThat(countOnFloors(building)).isEqualTo(1);

        // If a duplicate chain existed, a third tickSpawn would still have a second
        // queued
        // callback after pausing now; pausing proves only one callback is in flight.
        spawner.pause();
        scheduler.tickSpawn();
        spawner.start();
        scheduler.tickSpawn();
        assertThat(countOnFloors(building)).isEqualTo(2);
    }
}