package com.github.phidescode.elevatorsimapi;

import java.util.List;

public record FloorSnapshot(
        String number,
        boolean upPressed,
        boolean downPressed,
        DirectionIndicator indicator,
        List<PersonSnapshot> people) {
}