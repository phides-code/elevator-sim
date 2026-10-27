package com.github.phidescode.elevatorsimapi;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Runs floor advances and dwells on a real clock: 2 seconds per floor, 10
 * seconds of dwell.
 */
public class LiveMotionScheduler implements MotionScheduler {

    private static final long FLOOR_ADVANCE_SECONDS = 2;
    private static final long DWELL_SECONDS = 10;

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
     * Cancels any pending floor advance or dwell.
     */
    public void shutdown() {
        executor.shutdownNow();
    }
}