package com.github.phidescode.elevatorsimapi;

import java.util.List;

/**
 * Serializable view of a single floor for {@link BuildingSnapshot}.
 */
public record FloorSnapshot(
        String number,
        boolean hasUp,
        boolean hasDown,
        boolean upPressed,
        boolean downPressed,
        DirectionIndicator indicator,
        List<PersonSnapshot> people) {
}