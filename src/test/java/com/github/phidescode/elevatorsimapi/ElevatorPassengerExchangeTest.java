package com.github.phidescode.elevatorsimapi;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

public class ElevatorPassengerExchangeTest {
    @Test
    void exchangePassengers_whenDestinationIsThisFloor_riderStepsOff() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber seven = new FloorNumber("7");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, seven)));
        Floor arrivalFloor = new Floor(seven);
        Person alice = new Person("Alice", one, seven, new FloorLocation(one));

        elevator.setCurrentFloor(seven);
        elevator.addPerson(alice);

        elevator.exchangePassengers(arrivalFloor);

        assertThat(elevator.getPeople()).isEmpty();
        assertThat(arrivalFloor.getPeople()).containsExactly(alice);
        assertThat(alice.getLocation()).isEqualTo(new FloorLocation(seven));
    }

    @Test
    void exchangePassengers_whenRiderStepsOff_showsNameInGreenOnFloor() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber three = new FloorNumber("3");
        FloorNumber seven = new FloorNumber("7");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, three, seven)));
        Floor arrivalFloor = new Floor(seven);
        Person alice = new Person("Alice", one, seven, new FloorLocation(one));
        Person bob = new Person("Bob", seven, three, new FloorLocation(seven));
        String green = "\u001B[32m";
        String reset = "\u001B[0m";

        arrivalFloor.addPerson(bob);
        elevator.setCurrentFloor(seven);
        elevator.addPerson(alice);

        elevator.exchangePassengers(arrivalFloor);

        assertThat(arrivalFloor.toTerminalLines())
                .anyMatch(line -> line.contains(green + "Alice" + reset + "→7"));
        assertThat(arrivalFloor.toTerminalLines())
                .anyMatch(line -> line.contains("Bob→3") && !line.contains(green));
        assertThat(elevator.toTerminalLines())
                .noneMatch(line -> line.contains("Alice"));
    }

    @Test
    void exchangePassengers_whenRiderStepsOff_floorRowKeepsItsWidth() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber seven = new FloorNumber("7");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, seven)));
        Floor arrivalFloor = new Floor(seven);
        Person alice = new Person("Alice", one, seven, new FloorLocation(one));
        int plainWidth = arrivalFloor.toTerminalLines().getFirst().length();

        elevator.setCurrentFloor(seven);
        elevator.addPerson(alice);

        elevator.exchangePassengers(arrivalFloor);

        String aliceRow = arrivalFloor.toTerminalLines().getFirst();
        String visible = aliceRow.replaceAll("\u001B\\[[0-9;]*m", "");
        assertThat(visible).hasSize(plainWidth);
    }

    @Test
    void exchangePassengers_whenRiderStepsOff_returnsOneNoticeWithGreenName() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber seven = new FloorNumber("7");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, seven)));
        Floor arrivalFloor = new Floor(seven);
        Person alice = new Person("Alice", one, seven, new FloorLocation(one));
        String green = "\u001B[32m";
        String reset = "\u001B[0m";

        elevator.setCurrentFloor(seven);
        elevator.addPerson(alice);

        List<String> notices = elevator.exchangePassengers(arrivalFloor);

        assertThat(notices).containsExactly(green + "Alice" + reset + " arrived on floor 7");
    }
}
