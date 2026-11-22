package com.github.phidescode.elevatorsimapi;

import java.util.ArrayList;
import java.util.List;

/**
 * A tick-driven stand-in for the motion clock. Callers queue floor advances,
 * dwells, and spawn callbacks; tests run them one at a time. There is no real
 * delay.
 */
public class InstantMotionScheduler implements MotionScheduler {
    private final List<Runnable> floorAdvances = new ArrayList<>();
    private final List<Runnable> dwellCallbacks = new ArrayList<>();
    private final List<Runnable> spawnCallbacks = new ArrayList<>();

    /**
     * Queues a floor advance to run on the next {@link #tickFloorAdvance()}.
     *
     * @param advance The step to run.
     */
    @Override
    public void scheduleFloorAdvance(Runnable advance) {
        floorAdvances.add(advance);
    }

    /**
     * Runs the oldest queued floor advance, if any.
     */
    public void tickFloorAdvance() {
        if (floorAdvances.isEmpty()) {
            return;
        }
        floorAdvances.removeFirst().run();
    }

    /**
     * Queues a dwell end to run on the next {@link #tickDwell()}.
     *
     * @param dwell The dwell callback to run.
     */
    @Override
    public void scheduleDwell(Runnable dwell) {
        dwellCallbacks.add(dwell);
    }

    /**
     * Runs the oldest queued dwell, if any.
     */
    public void tickDwell() {
        if (dwellCallbacks.isEmpty()) {
            return;
        }
        dwellCallbacks.removeFirst().run();
    }

    /**
     * Queues a spawn callback to run on the next {@link #tickSpawn()}.
     *
     * @param spawn The spawn callback to run.
     */
    @Override
    public void scheduleSpawn(Runnable spawn) {
        spawnCallbacks.add(spawn);
    }

    /**
     * Runs the oldest queued spawn callback, if any.
     */
    public void tickSpawn() {
        if (spawnCallbacks.isEmpty()) {
            return;
        }
        spawnCallbacks.removeFirst().run();
    }

}
