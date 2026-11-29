package com.github.phidescode.elevatorsimapi;

import java.util.List;

/**
 * Serializable view of a single elevator car for {@link BuildingSnapshot}.
 */
public record CarSnapshot(
        int id,
        ElevatorStatus status,
        String floor,
        DoorStatus doors,
        DirectionIndicator direction,
        String nextStop,
        List<String> cabinButtons,
        List<PersonSnapshot> people) {
}