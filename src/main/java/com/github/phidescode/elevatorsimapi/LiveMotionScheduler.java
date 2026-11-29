package com.github.phidescode.elevatorsimapi;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Runs floor advances, dwells, and rider spawns on a single real-time clock:
 * 2 seconds per floor, 5 seconds of dwell, and 10 seconds between spawns.
 */
public class LiveMotionScheduler implements MotionScheduler {

    private static final long FLOOR_ADVANCE_SECONDS = 2;
    private static final long DWELL_SECONDS = 5;
    private static final long SPAWN_INTERVAL_SECONDS = 10;

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "elevator-motion");
        thread.setDaemon(true);
        return thread;
    });

    @Override
    public void scheduleFloorAdvance(Runnable advance) {
        executor.schedule(advance, FLOOR_ADVANCE_SECONDS, TimeUnit.SECONDS);
    }

    @Override
    public void scheduleDwell(Runnable dwell) {
        executor.schedule(dwell, DWELL_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * Cancels any pending floor advance, dwell, or spawn callback.
     */
    public void shutdown() {
        executor.shutdownNow();
    }

    @Override
    public void scheduleSpawn(Runnable spawn) {
        executor.schedule(spawn, SPAWN_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

}