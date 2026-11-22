package com.github.phidescode.elevatorsimapi;

/**
 * Clock abstraction for elevator motion and rider spawning. Production uses
 * {@link LiveMotionScheduler}; tests use {@link InstantMotionScheduler} to
 * drive callbacks deterministically without sleeping.
 */
public interface MotionScheduler {
    /** Schedules one floor advance step. */
    void scheduleFloorAdvance(Runnable advance);

    /** Schedules the end of an open-door dwell. */
    void scheduleDwell(Runnable dwell);

    /** Schedules the next automatic rider spawn check. */
    void scheduleSpawn(Runnable spawn);
}