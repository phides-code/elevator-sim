package com.github.phidescode.elevatorsimapi;

import java.util.ArrayList;
import java.util.List;

public class InstantMotionScheduler {
    private final List<Runnable> floorAdvances = new ArrayList<>();
    private final List<Runnable> dwellCallbacks = new ArrayList<>();

    public void scheduleFloorAdvance(Runnable advance) {
        floorAdvances.add(advance);
    }

    public void tickFloorAdvance() {
        if (floorAdvances.isEmpty()) {
            return;
        }
        floorAdvances.removeFirst().run();
    }

    public void scheduleDwell(Runnable dwell) {
        dwellCallbacks.add(dwell);
    }

    public void tickDwell() {
        if (dwellCallbacks.isEmpty()) {
            return;
        }
        dwellCallbacks.removeFirst().run();
    }
}
