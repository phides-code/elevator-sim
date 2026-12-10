package com.github.phidescode.elevatorsimapi;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;

class ElevatorMovementTest {
    @Test
    void depart_whenHasNextStop_setsMovingAndShutsDoors() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));
        Floor departureFloor = new Floor(one);

        elevator.requestStop(five);
        elevator.depart(departureFloor);

        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(elevator.getDoorStatus()).isEqualTo(DoorStatus.DOORS_SHUT);
        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(elevator.getNextStop()).isEqualTo(five);
    }

    @Test
    void depart_clearsMatchingHallCallAndTurnsIndicatorOff() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Floor departureFloor = new Floor(one);
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));

        departureFloor.getCallButton().setUpPressed(true);
        departureFloor.getCallButton().setDownPressed(true);
        departureFloor.setDirectionIndicator(DirectionIndicator.UP);

        elevator.requestStop(five);

        elevator.depart(departureFloor);

        assertThat(departureFloor.getCallButton().isUpPressed()).isFalse();
        assertThat(departureFloor.getCallButton().isDownPressed()).isTrue();
        assertThat(departureFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.OFF);
    }

    @Test
    void arrive_atNextStop_setsStoppedAndOpensDoors() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));
        Floor departureFloor = new Floor(one);
        Floor arrivalFloor = new Floor(five);

        elevator.requestStop(five);
        elevator.depart(departureFloor);
        elevator.setCurrentFloor(five);
        elevator.arrive(arrivalFloor);

        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.STOPPED);
        assertThat(elevator.getDoorStatus()).isEqualTo(DoorStatus.DOORS_OPEN);
        assertThat(elevator.getCurrentFloor()).isEqualTo(five);
    }

    @Test
    void arrive_atNextStop_clearsCabinButtonAndRemovesStop() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));
        Floor departureFloor = new Floor(one);
        Floor arrivalFloor = new Floor(five);

        elevator.getButtonPanel().pressButton(five);
        elevator.requestStop(five);
        elevator.depart(departureFloor);
        elevator.setCurrentFloor(five);
        elevator.arrive(arrivalFloor);

        assertThat(elevator.getButtonPanel().isButtonPressed(five)).isFalse();
        assertThat(elevator.getStops()).isEmpty();
        assertThat(elevator.getNextStop()).isNull();
    }

    @Test
    void arrive_setsFloorDirectionIndicatorToElevatorTravelDirection() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));
        Floor departureFloor = new Floor(one);
        Floor arrivalFloor = new Floor(five);

        elevator.requestStop(five);
        elevator.depart(departureFloor);
        elevator.setCurrentFloor(five);
        elevator.arrive(arrivalFloor);

        assertThat(arrivalFloor.getDirectionIndicator())
                .isEqualTo(DirectionIndicator.UP);
    }

    @Test
    void advanceOneFloor_whenMovingUp_movesCurrentFloorTowardNextStop() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber two = new FloorNumber("2");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, two, five)));
        Floor departureFloor = new Floor(one);

        elevator.requestStop(five);
        elevator.depart(departureFloor);

        elevator.advanceOneFloor();

        assertThat(elevator.getCurrentFloor()).isEqualTo(two);
        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(elevator.getNextStop()).isEqualTo(five);
    }

    @Test
    void advanceOneFloor_ontoNextStop_thenArriveAtStop() {
        FloorNumber four = new FloorNumber("4");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(four, five)));
        Floor departureFloor = new Floor(four);
        Floor arrivalFloor = new Floor(five);

        elevator.setCurrentFloor(four);
        elevator.requestStop(five);
        elevator.depart(departureFloor);

        elevator.advanceOneFloor();

        assertThat(elevator.getCurrentFloor()).isEqualTo(five);
        assertThat(elevator.getCurrentFloor()).isEqualTo(elevator.getNextStop());
        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.MOVING);

        elevator.arrive(arrivalFloor);

        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.STOPPED);
        assertThat(elevator.getDoorStatus()).isEqualTo(DoorStatus.DOORS_OPEN);
        assertThat(elevator.getStops()).isEmpty();
        assertThat(arrivalFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.UP);
    }

    @Test
    void onDwellElapsed_whenNoMoreStops_goesIdle() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));
        Floor departureFloor = new Floor(one);
        Floor arrivalFloor = new Floor(five);

        elevator.requestStop(five);
        elevator.depart(departureFloor);
        elevator.setCurrentFloor(five);
        elevator.arrive(arrivalFloor);

        elevator.onDwellElapsed(arrivalFloor);

        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.IDLE);
        assertThat(elevator.getDoorStatus()).isEqualTo(DoorStatus.DOORS_SHUT);
        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.OFF);
        assertThat(arrivalFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.OFF);
    }

    @Test
    void onDwellElapsed_whenMoreStopsRemain_departsAgain() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber three = new FloorNumber("3");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, three, five)));
        Floor firstFloor = new Floor(one);
        Floor thirdFloor = new Floor(three);

        thirdFloor.getCallButton().setUpPressed(true);
        thirdFloor.getCallButton().setDownPressed(true);

        elevator.requestStop(three);
        elevator.requestStop(five);
        elevator.depart(firstFloor);
        elevator.setCurrentFloor(three);
        elevator.arrive(thirdFloor);

        elevator.onDwellElapsed(thirdFloor);

        assertThat(elevator.getStatus()).isEqualTo(ElevatorStatus.MOVING);
        assertThat(elevator.getDoorStatus()).isEqualTo(DoorStatus.DOORS_SHUT);
        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(elevator.getNextStop()).isEqualTo(five);
        assertThat(thirdFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.OFF);
        assertThat(thirdFloor.getCallButton().isUpPressed()).isFalse();
        assertThat(thirdFloor.getCallButton().isDownPressed()).isTrue();
    }

    @Test
    void arrive_atEndOfUpTrip_withDownHallCall_showsDownAndClearsButton() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, five)));
        Floor arrivalFloor = new Floor(five);
        arrivalFloor.getCallButton().setDownPressed(true);

        elevator.requestStop(five);
        elevator.setCurrentFloor(five);
        elevator.arrive(arrivalFloor);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(arrivalFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(arrivalFloor.getCallButton().isDownPressed()).isFalse();
        assertThat(elevator.getStops()).isEmpty();
    }

    @Test
    void arrive_atEndOfUpTrip_withCabinLampBehind_reversesAndAdoptsIt() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber two = new FloorNumber("2");
        FloorNumber four = new FloorNumber("4");
        FloorNumber five = new FloorNumber("5");
        ButtonPanel panel = new ButtonPanel(List.of(one, two, five));
        Elevator elevator = new Elevator(1, panel);
        Floor arrivalFloor = new Floor(five);

        elevator.requestStop(five);
        elevator.setCurrentFloor(four);
        panel.pressButton(two);
        elevator.requestStop(two);
        elevator.setCurrentFloor(five);

        elevator.arrive(arrivalFloor);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(elevator.getStops()).containsExactly(two);
        assertThat(panel.isButtonPressed(two)).isTrue();
        assertThat(arrivalFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.DOWN);

    }

    @Test
    void arrive_atEndOfUpTrip_withTwoCabinLampsBehind_adoptsNearestFirst() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber three = new FloorNumber("3");
        FloorNumber six = new FloorNumber("6");
        ButtonPanel panel = new ButtonPanel(List.of(one, three, six));
        Elevator elevator = new Elevator(1, panel);
        Floor arrivalFloor = new Floor(six);

        elevator.requestStop(six);
        elevator.setCurrentFloor(new FloorNumber("5"));
        panel.pressButton(one);
        panel.pressButton(three);
        elevator.requestStop(one);
        elevator.requestStop(three);
        elevator.setCurrentFloor(six);

        elevator.arrive(arrivalFloor);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(elevator.getStops()).containsExactly(three, one);
        assertThat(panel.isButtonPressed(one)).isTrue();
        assertThat(panel.isButtonPressed(three)).isTrue();
        assertThat(arrivalFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.DOWN);
    }

    @Test
    void arrive_atIntermediateStop_leavesCabinLampBehindForLater() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber five = new FloorNumber("5");
        FloorNumber eight = new FloorNumber("8");
        ButtonPanel panel = new ButtonPanel(List.of(one, five, eight));
        Elevator elevator = new Elevator(1, panel);
        Floor arrivalFloor = new Floor(five);

        elevator.requestStop(five);
        elevator.requestStop(eight);
        elevator.setCurrentFloor(new FloorNumber("3"));
        panel.pressButton(one);
        elevator.requestStop(one);
        elevator.setCurrentFloor(five);

        elevator.arrive(arrivalFloor);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(elevator.getStops()).containsExactly(eight);
        assertThat(panel.isButtonPressed(one)).isTrue();
        assertThat(arrivalFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.UP);
    }

    @Test
    void arrive_atEndOfDownTrip_withCabinLampAbove_reversesAndAdoptsIt() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber ten = new FloorNumber("10");
        ButtonPanel panel = new ButtonPanel(List.of(one, ten));
        Elevator elevator = new Elevator(1, panel);
        Floor arrivalFloor = new Floor(one);

        elevator.setCurrentFloor(new FloorNumber("5"));
        elevator.requestStop(one);
        panel.pressButton(ten);
        elevator.requestStop(ten);
        elevator.setCurrentFloor(one);

        elevator.arrive(arrivalFloor);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(elevator.getStops()).containsExactly(ten);
        assertThat(panel.isButtonPressed(ten)).isTrue();
        assertThat(arrivalFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.UP);
    }

    @Test
    void arrive_atEndOfUpTrip_withCabinLampAndDownHallCall_clearsHallAndAdoptsLamp() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber two = new FloorNumber("2");
        FloorNumber five = new FloorNumber("5");
        ButtonPanel panel = new ButtonPanel(List.of(one, two, five));
        Elevator elevator = new Elevator(1, panel);
        Floor arrivalFloor = new Floor(five);
        arrivalFloor.getCallButton().setDownPressed(true);

        elevator.requestStop(five);
        elevator.setCurrentFloor(new FloorNumber("4"));
        panel.pressButton(two);
        elevator.requestStop(two);
        elevator.setCurrentFloor(five);

        elevator.arrive(arrivalFloor);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(arrivalFloor.getCallButton().isDownPressed()).isFalse();
        assertThat(elevator.getStops()).containsExactly(two);
        assertThat(panel.isButtonPressed(two)).isTrue();
        assertThat(arrivalFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.DOWN);
    }

    @Test
    void arrive_atTopFloor_withEmptyStops_reversesToDownEvenWithoutHallCall() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber six = new FloorNumber("6");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, six)));
        Floor arrivalFloor = new Floor(six, false, true);

        elevator.requestStop(six);
        elevator.setCurrentFloor(six);
        elevator.arrive(arrivalFloor);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(arrivalFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.DOWN);
        assertThat(arrivalFloor.getCallButton().isDownPressed()).isFalse();
        assertThat(elevator.getStops()).isEmpty();
    }

    @Test
    void arrive_atBottomFloor_withEmptyStops_reversesToUpEvenWithoutHallCall() {
        FloorNumber one = new FloorNumber("1");
        FloorNumber six = new FloorNumber("6");
        Elevator elevator = new Elevator(1, new ButtonPanel(List.of(one, six)));
        Floor arrivalFloor = new Floor(one, true, false);

        elevator.setCurrentFloor(six);
        elevator.requestStop(one);
        elevator.setCurrentFloor(one);
        elevator.arrive(arrivalFloor);

        assertThat(elevator.getTravelDirection()).isEqualTo(DirectionIndicator.UP);
        assertThat(arrivalFloor.getDirectionIndicator()).isEqualTo(DirectionIndicator.UP);
        assertThat(arrivalFloor.getCallButton().isUpPressed()).isFalse();
        assertThat(elevator.getStops()).isEmpty();
    }
}
