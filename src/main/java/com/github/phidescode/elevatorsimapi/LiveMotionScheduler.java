package com.github.phidescode.elevatorsimapi;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs floor advances, dwells, and rider spawns on a single real-time clock:
 * 2 seconds per floor, 5 seconds of dwell, and 10 seconds between spawns.
 */
public class LiveMotionScheduler implements MotionScheduler {

    private static final Logger LOG = LoggerFactory.getLogger(LiveMotionScheduler.class);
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

    @Override
    public void scheduleSpawn(Runnable spawn) {
        executor.schedule(spawn, SPAWN_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * Creates a cancellable {@link MotionScheduler} backed by this shared clock.
     * Closing the scope cancels only callbacks scheduled through it, leaving
     * other sessions and this scheduler running.
     *
     * @return A session-scoped scheduler view.
     */
    public ScopedMotionScheduler createScope() {
        return new ScopedMotionScheduler(this);
    }

    /**
     * Runs {@code task} periodically on this scheduler's thread (e.g. idle
     * session eviction), catching runtime exceptions so the sweep keeps running.
     *
     * @param task            Periodic action to run.
     * @param intervalSeconds Delay between runs, in seconds.
     */
    public void schedulePeriodic(Runnable task, long intervalSeconds) {
        executor.scheduleWithFixedDelay(() -> {
            try {
                task.run();
            } catch (RuntimeException e) {
                LOG.warn("Periodic maintenance task failed", e);
            }
        }, intervalSeconds, intervalSeconds, TimeUnit.SECONDS);
    }

    /**
     * Cancels any pending floor advance, dwell, spawn, or periodic callback.
     */
    public void shutdown() {
        executor.shutdownNow();
    }

    /**
     * Session-scoped view over a shared {@link LiveMotionScheduler}. Calling
     * {@link #close()} cancels all pending callbacks scheduled in this scope and
     * ignores subsequent schedule calls.
     */
    public static final class ScopedMotionScheduler implements MotionScheduler, AutoCloseable {

        private final LiveMotionScheduler parent;
        private final Set<ScheduledFuture<?>> pending = ConcurrentHashMap.newKeySet();
        private volatile boolean closed;

        private ScopedMotionScheduler(LiveMotionScheduler parent) {
            this.parent = parent;
        }

        @Override
        public void scheduleFloorAdvance(Runnable advance) {
            schedule(advance, FLOOR_ADVANCE_SECONDS);
        }

        @Override
        public void scheduleDwell(Runnable dwell) {
            schedule(dwell, DWELL_SECONDS);
        }

        @Override
        public void scheduleSpawn(Runnable spawn) {
            schedule(spawn, SPAWN_INTERVAL_SECONDS);
        }

        /**
         * Cancels all pending callbacks scheduled through this scope.
         */
        @Override
        public void close() {
            closed = true;
            for (ScheduledFuture<?> future : pending) {
                future.cancel(false);
            }
            pending.clear();
        }

        int pendingCount() {
            return pending.size();
        }

        private void schedule(Runnable task, long delaySeconds) {
            if (closed) {
                return;
            }
            AtomicReference<ScheduledFuture<?>> ref = new AtomicReference<>();
            ScheduledFuture<?> future = parent.executor.schedule(() -> {
                ScheduledFuture<?> self = ref.get();
                if (self != null) {
                    pending.remove(self);
                }
                if (!closed) {
                    task.run();
                }
            }, delaySeconds, TimeUnit.SECONDS);
            ref.set(future);
            if (closed) {
                future.cancel(false);
            } else {
                pending.add(future);
                if (future.isDone()) {
                    pending.remove(future);
                }
            }
        }
    }

}