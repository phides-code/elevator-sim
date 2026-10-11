package com.github.phidescode.elevatorsimapi;

import java.util.ArrayList;
import java.util.List;

public class InstantMotionScheduler {
    private final List<Runnable> floorAdvances = new ArrayList<>();

    public void scheduleFloorAdvance(Runnable advance) {
        floorAdvances.add(advance);
    }

    public void tickFloorAdvance() {
        if (floorAdvances.isEmpty()) {
            return;
        }
        floorAdvances.removeFirst().run();
    }
}