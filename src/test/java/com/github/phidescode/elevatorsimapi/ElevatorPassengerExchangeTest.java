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

    @Test
    void exchangePassengers_whenCarGoingUp_personHeadedUpBoards() {
        FloorNumber three = new FloorNumber("3");
        FloorNumber five = new FloorNumber("5");
        FloorNumber seven = new FloorNumber("7");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(three, five, seven)));
        Floor floorThree = new Floor(three);
        Person bob = new Person("Bob", three, five, new FloorLocation(three));
        floorThree.addPerson(bob);

        elevator.setCurrentFloor(three);
        elevator.requestStop(seven);

        elevator.exchangePassengers(floorThree);

        assertThat(elevator.getPeople()).containsExactly(bob);
        assertThat(floorThree.getPeople()).isEmpty();
        assertThat(bob.getLocation()).isEqualTo(new ElevatorLocation(1));
    }

    @Test
    void exchangePassengers_whenCarGoingUp_personHeadedDownStays() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber three = new FloorNumber("3");
        FloorNumber seven = new FloorNumber("7");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, three, seven)));
        Floor floorThree = new Floor(three);
        Person carol = new Person("Carol", three, one, new FloorLocation(three));
        floorThree.addPerson(carol);

        elevator.setCurrentFloor(three);
        elevator.requestStop(seven);

        elevator.exchangePassengers(floorThree);

        assertThat(elevator.getPeople()).isEmpty();
        assertThat(floorThree.getPeople()).containsExactly(carol);
        assertThat(carol.getLocation()).isEqualTo(new FloorLocation(three));
    }

    @Test
    void exchangePassengers_whenPersonBoards_stopListAndCabinButtonsUnchanged() {
        FloorNumber three = new FloorNumber("3");
        FloorNumber five = new FloorNumber("5");
        FloorNumber seven = new FloorNumber("7");
        ButtonPanel panel = new ButtonPanel(List.of(three, five, seven));
        Elevator elevator = new Elevator(1, panel);
        Floor floorThree = new Floor(three);
        Person bob = new Person("Bob", three, five, new FloorLocation(three));
        floorThree.addPerson(bob);

        elevator.setCurrentFloor(three);
        elevator.requestStop(seven);

        elevator.exchangePassengers(floorThree);

        assertThat(elevator.getPeople()).containsExactly(bob);
        assertThat(elevator.getStops()).containsExactly(seven);
        assertThat(panel.getPressedFloors()).isEmpty();
    }

    @Test
    void exchangePassengers_whenRiderStepsOff_isNotPickedUpAgain() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        FloorNumber eight = new FloorNumber("8");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five, eight)));
        Floor floorFive = new Floor(five);
        Person alice = new Person("Alice", one, five, new FloorLocation(one));

        elevator.setCurrentFloor(five);
        elevator.requestStop(eight);
        elevator.addPerson(alice);

        elevator.exchangePassengers(floorFive);

        assertThat(elevator.getPeople()).isEmpty();
        assertThat(floorFive.getPeople()).containsExactly(alice);
        assertThat(alice.getLocation()).isEqualTo(new FloorLocation(five));
    }

    @Test
    void exchangePassengers_afterReverseAtTop_boardsDownBoundOnly() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber two = new FloorNumber("2");
        FloorNumber five = new FloorNumber("5");
        FloorNumber eight = new FloorNumber("8");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, two, five, eight)));
        Floor floorFive = new Floor(five);
        Person dan = new Person("Dan", five, two, new FloorLocation(five));
        Person eve = new Person("Eve", five, eight, new FloorLocation(five));
        floorFive.addPerson(dan);
        floorFive.addPerson(eve);
        floorFive.getCallButton().setDownPressed(true);

        elevator.requestStop(five);
        elevator.setCurrentFloor(five);
        elevator.arrive(floorFive);

        elevator.exchangePassengers(floorFive);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(elevator.getPeople()).containsExactly(dan);
        assertThat(floorFive.getPeople()).containsExactly(eve);
    }

    @Test
    void exchangePassengers_atTopFloor_afterArrive_boardsDownBoundWithoutDownHallLit() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber two = new FloorNumber("2");
        FloorNumber six = new FloorNumber("6");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, two, six)));
        Floor topFloor = new Floor(six, false, true);
        Person dan = new Person("Dan", six, two, new FloorLocation(six));
        Person eve = new Person("Eve", six, one, new FloorLocation(six));
        topFloor.addPerson(dan);
        topFloor.addPerson(eve);

        elevator.requestStop(six);
        elevator.setCurrentFloor(six);
        elevator.arrive(topFloor);

        elevator.exchangePassengers(topFloor);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(elevator.getPeople()).containsExactly(dan, eve);
        assertThat(topFloor.getPeople()).isEmpty();
        assertThat(topFloor.getCallButton().isDownPressed()).isFalse();
    }

    @Test
    void exchangePassengers_atBottomFloor_afterArrive_boardsUpBoundWithoutUpHallLit() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber two = new FloorNumber("2");
        FloorNumber six = new FloorNumber("6");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, two, six)));
        Floor bottomFloor = new Floor(one, true, false);
        Person alice = new Person("Alice", one, two, new FloorLocation(one));
        Person bob = new Person("Bob", one, six, new FloorLocation(one));
        bottomFloor.addPerson(alice);
        bottomFloor.addPerson(bob);

        elevator.setCurrentFloor(six);
        elevator.requestStop(one);
        elevator.setCurrentFloor(one);
        elevator.arrive(bottomFloor);

        elevator.exchangePassengers(bottomFloor);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(elevator.getPeople()).containsExactly(alice, bob);
        assertThat(bottomFloor.getPeople()).isEmpty();
        assertThat(bottomFloor.getCallButton().isUpPressed()).isFalse();
    }

    @Test
    void exchangePassengers_whenCarHasNoDirection_nobodyBoards() {
        FloorNumber three = new FloorNumber("3");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(three, five)));
        Floor floorThree = new Floor(three);
        Person bob = new Person("Bob", three, five, new FloorLocation(three));
        floorThree.addPerson(bob);

        elevator.setCurrentFloor(three);

        elevator.exchangePassengers(floorThree);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.OFF);
        assertThat(elevator.getPeople()).isEmpty();
        assertThat(floorThree.getPeople()).containsExactly(bob);
    }

    @Test
    void hallCall_whenCarArrivesGoingTheirWay_personBoards() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber three = new FloorNumber("3");
        FloorNumber seven = new FloorNumber("7");
        building.addPerson(three, seven, "Alice");
        Person alice = building.findFloor(three).getPeople().getFirst();

        controller.handleHallCall(three, DirectionIndicator.UP);
        scheduler.tickFloorAdvance();
        scheduler.tickFloorAdvance();

        assertThat(car.getCurrentFloor()).isEqualTo(three);
        assertThat(car.getPeople()).containsExactly(alice);
        assertThat(building.findFloor(three).getPeople()).isEmpty();
        assertThat(car.getStops()).isEmpty();
        assertThat(car.getButtonPanel().isButtonPressed(seven)).isFalse();
    }

    @Test
    void cabinButton_atRidersDestination_riderStepsOffWithGreenNameAndNotice() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber three = new FloorNumber("3");
        FloorNumber seven = new FloorNumber("7");
        String green = "\u001B[32m";
        String reset = "\u001B[0m";
        building.addPerson(three, seven, "Alice");
        Person alice = building.findFloor(three).getPeople().getFirst();

        controller.handleHallCall(three, DirectionIndicator.UP);
        scheduler.tickFloorAdvance();
        scheduler.tickFloorAdvance();

        controller.pressCabinButton(car.getId(), seven);
        scheduler.tickDwell();
        for (int step = 0; step < 4; step++) {
            scheduler.tickFloorAdvance();
        }

        Floor floorSeven = building.findFloor(seven);
        assertThat(car.getCurrentFloor()).isEqualTo(seven);
        assertThat(car.getPeople()).isEmpty();
        assertThat(floorSeven.getPeople()).containsExactly(alice);
        assertThat(floorSeven.toTerminalLines())
                .anyMatch(line -> line.contains(green + "Alice" + reset + "→7"));
        assertThat(controller.drainNotices())
                .containsExactly(green + "Alice" + reset + " arrived on floor 7");
    }

    @Test
    void hallCall_atRidersDestination_riderStepsOffWithGreenNameAndNotice() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber three = new FloorNumber("3");
        FloorNumber seven = new FloorNumber("7");
        String green = "\u001B[32m";
        String reset = "\u001B[0m";
        building.addPerson(three, seven, "Alice");
        Person alice = building.findFloor(three).getPeople().getFirst();

        controller.handleHallCall(three, DirectionIndicator.UP);
        scheduler.tickFloorAdvance();
        scheduler.tickFloorAdvance();

        controller.handleHallCall(seven, DirectionIndicator.UP);
        scheduler.tickDwell();
        for (int step = 0; step < 4; step++) {
            scheduler.tickFloorAdvance();
        }

        Floor floorSeven = building.findFloor(seven);
        assertThat(car.getCurrentFloor()).isEqualTo(seven);
        assertThat(car.getPeople()).isEmpty();
        assertThat(floorSeven.getPeople()).containsExactly(alice);
        assertThat(floorSeven.toTerminalLines())
                .anyMatch(line -> line.contains(green + "Alice" + reset + "→7"));
        assertThat(controller.drainNotices())
                .containsExactly(green + "Alice" + reset + " arrived on floor 7");
    }

    @Test
    void hallCall_whenIdleCarAlreadyThere_opensDoorsAndPersonBoards() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber one = new FloorNumber("1");
        FloorNumber ten = new FloorNumber("10");
        building.addPerson(one, ten, "Alice");
        Person alice = building.findFloor(one).getPeople().getFirst();

        controller.handleHallCall(one, DirectionIndicator.UP);

        assertThat(car.getCurrentFloor()).isEqualTo(one);
        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.STOPPED);
        assertThat(car.getDoorStatus()).isEqualTo(DoorStatus.DOORS_OPEN);
        assertThat(car.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(building.findFloor(one).getDirectionIndicator()).isEqualTo(DirectionIndicator.UP);
        assertThat(building.findFloor(one).getCallButton().isUpPressed()).isFalse();
        assertThat(car.getPeople()).containsExactly(alice);
        assertThat(building.findFloor(one).getPeople()).isEmpty();
        assertThat(car.getStops()).isEmpty();

        scheduler.tickDwell();

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.IDLE);
        assertThat(car.getDoorStatus()).isEqualTo(DoorStatus.DOORS_SHUT);
        assertThat(car.getTravelDirection()).isEqualTo(DirectionIndicator.OFF);
        assertThat(car.getPeople()).containsExactly(alice);
    }

    @Test
    void removeArrivedPeople_removesOnlyArrivedRidersFromFloor() {
        FloorNumber seven = new FloorNumber("7");
        FloorNumber two = new FloorNumber("2");
        Floor floorSeven = new Floor(seven);
        Person alice = new Person("Alice", two, seven, new FloorLocation(seven));
        alice.markArrived();
        Person bob = new Person("Bob", seven, two, new FloorLocation(seven));
        floorSeven.addPerson(alice);
        floorSeven.addPerson(bob);

        floorSeven.removeArrivedPeople();

        assertThat(floorSeven.getPeople()).containsExactly(bob);
    }

    @Test
    void onDwellElapsed_whenParkingIdle_clearsArrivedRidersFromFloor() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber seven = new FloorNumber("7");
        Elevator car = new Elevator(1, new ButtonPanel(List.of(one, seven)));
        Floor floorSeven = new Floor(seven);
        Person alice = new Person("Alice", one, seven, new FloorLocation(seven));
        alice.markArrived();
        Person bob = new Person("Bob", seven, one, new FloorLocation(seven));
        floorSeven.addPerson(alice);
        floorSeven.addPerson(bob);
        car.setCurrentFloor(seven);

        car.onDwellElapsed(floorSeven);

        assertThat(floorSeven.getPeople()).containsExactly(bob);
    }

    @Test
    void onDwellElapsed_whenContinuingToNextStop_clearsArrivedRidersFromFloor() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        FloorNumber eight = new FloorNumber("8");
        Elevator car = new Elevator(1, new ButtonPanel(List.of(one, five, eight)));
        Floor floorFive = new Floor(five);
        Person alice = new Person("Alice", one, five, new FloorLocation(five));
        alice.markArrived();
        Person bob = new Person("Bob", five, one, new FloorLocation(five));
        floorFive.addPerson(alice);
        floorFive.addPerson(bob);
        car.setCurrentFloor(five);
        car.requestStop(eight);

        car.onDwellElapsed(floorFive);

        assertThat(car.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(floorFive.getPeople()).containsExactly(bob);
    }

    @Test
    void arrival_incrementsDeliveredCount_andDwellClearsArrivedRidersFromFloor() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber three = new FloorNumber("3");
        FloorNumber seven = new FloorNumber("7");
        building.addPerson(three, seven, "Alice");
        building.addPerson(three, seven, "Bob");

        assertThat(building.getDeliveredCount()).isZero();

        controller.handleHallCall(three, DirectionIndicator.UP);
        scheduler.tickFloorAdvance();
        scheduler.tickFloorAdvance();

        controller.pressCabinButton(car.getId(), seven);
        scheduler.tickDwell();
        for (int step = 0; step < 4; step++) {
            scheduler.tickFloorAdvance();
        }

        assertThat(building.getDeliveredCount()).isEqualTo(2);
        assertThat(building.findFloor(seven).getPeople()).hasSize(2);

        scheduler.tickDwell();

        assertThat(building.findFloor(seven).getPeople()).isEmpty();
        assertThat(building.getDeliveredCount()).isEqualTo(2);
    }

    @Test
    void personAddedDuringDwell_goingSameWay_boardsOpenCarWithoutPressingButtons() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber three = new FloorNumber("3");
        FloorNumber seven = new FloorNumber("7");
        FloorNumber nine = new FloorNumber("9");
        building.addPerson(three, seven, "Alice");

        controller.handleHallCall(three, DirectionIndicator.UP);
        scheduler.tickFloorAdvance();
        scheduler.tickFloorAdvance();

        // Car is now dwelling on floor 3 with doors open, headed UP.
        building.addPerson(three, nine, "Bob");

        assertThat(car.getPeople())
                .extracting(Person::getName)
                .containsExactly("Alice", "Bob");
        assertThat(building.findFloor(three).getPeople()).isEmpty();
        assertThat(car.getStops()).isEmpty();
        assertThat(car.getButtonPanel().getPressedFloors()).isEmpty();
    }

    @Test
    void personAddedDuringDwell_goingOppositeWay_staysOnFloor() {
        Building building = new Building(10, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        ElevatorController controller = new ElevatorController(building, scheduler);
        Elevator car = building.getElevators().getFirst();
        FloorNumber one = new FloorNumber("1");
        FloorNumber three = new FloorNumber("3");
        FloorNumber seven = new FloorNumber("7");
        building.addPerson(three, seven, "Alice");

        controller.handleHallCall(three, DirectionIndicator.UP);
        scheduler.tickFloorAdvance();
        scheduler.tickFloorAdvance();

        // Car is now dwelling on floor 3 with doors open, headed UP.
        building.addPerson(three, one, "Carol");

        assertThat(car.getPeople())
                .extracting(Person::getName)
                .containsExactly("Alice");
        assertThat(building.findFloor(three).getPeople())
                .extracting(Person::getName)
                .containsExactly("Carol");
    }
}
