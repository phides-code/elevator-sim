package com.github.phidescode.elevatorsimapi;

public interface MotionScheduler {
    void scheduleFloorAdvance(Runnable advance);

    void scheduleDwell(Runnable dwell);
}