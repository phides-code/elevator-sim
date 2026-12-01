package com.github.phidescode.elevatorsimapi;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

public class SessionStoreTest {

    private static final class MutableClock extends Clock {
        private Instant current;

        MutableClock(Instant start) {
            this.current = start;
        }

        void advance(Duration delta) {
            this.current = this.current.plus(delta);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }

    @Test
    void resolve_unknownOrNullId_createsDistinctSessions_andReusesKnownId() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        SessionStore store = new SessionStore(
                () -> ElevatorWeb.createSession(5, 1, new InstantMotionScheduler(), () -> {
                }),
                Duration.ofMinutes(10),
                10,
                clock);

        SessionStore.Resolution first = store.resolve(null);
        SessionStore.Resolution second = store.resolve("non-existent-id");
        SessionStore.Resolution reused = store.resolve(first.sessionId());

        assertThat(first.created()).isTrue();
        assertThat(second.created()).isTrue();
        assertThat(first.sessionId()).isNotEqualTo(second.sessionId());
        assertThat(first.session()).isNotSameAs(second.session());
        assertThat(reused.created()).isFalse();
        assertThat(reused.session()).isSameAs(first.session());
        assertThat(store.activeCount()).isEqualTo(2);
    }

    @Test
    void evictIdle_closesExpiredSessions_pausingSpawnerAndRunningCleanupHook() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        AtomicInteger closedCount = new AtomicInteger();
        SessionStore store = new SessionStore(
                () -> ElevatorWeb.createSession(5, 1, new InstantMotionScheduler(), closedCount::incrementAndGet),
                Duration.ofMinutes(5),
                10,
                clock);

        SessionStore.Resolution res = store.resolve(null);
        res.session().getSpawner().start();
        assertThat(res.session().getSpawner().isRunning()).isTrue();

        clock.advance(Duration.ofMinutes(4));
        assertThat(store.evictIdle()).isZero();
        assertThat(store.activeCount()).isEqualTo(1);

        clock.advance(Duration.ofMinutes(1));
        assertThat(store.evictIdle()).isEqualTo(1);
        assertThat(store.activeCount()).isZero();
        assertThat(res.session().getSpawner().isRunning()).isFalse();
        assertThat(closedCount.get()).isEqualTo(1);
    }

    @Test
    void resolve_touchingSession_extendsLifetimePastOriginalTimeout() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        SessionStore store = new SessionStore(
                () -> ElevatorWeb.createSession(5, 1, new InstantMotionScheduler(), () -> {
                }),
                Duration.ofMinutes(5),
                10,
                clock);

        SessionStore.Resolution created = store.resolve(null);

        clock.advance(Duration.ofMinutes(4));
        SessionStore.Resolution touched = store.resolve(created.sessionId());
        assertThat(touched.created()).isFalse();

        clock.advance(Duration.ofMinutes(4));
        assertThat(store.evictIdle()).isZero();
        assertThat(store.activeCount()).isEqualTo(1);
    }

    @Test
    void resolve_whenAtMaxSessions_evictsLeastRecentlyUsedAndClosesIt() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        List<Integer> closedOrder = new ArrayList<>();
        AtomicInteger nextNumber = new AtomicInteger(1);
        SessionStore store = new SessionStore(
                () -> {
                    int num = nextNumber.getAndIncrement();
                    return ElevatorWeb.createSession(5, 1, new InstantMotionScheduler(), () -> closedOrder.add(num));
                },
                Duration.ofMinutes(15),
                2,
                clock);

        SessionStore.Resolution first = store.resolve(null);
        clock.advance(Duration.ofSeconds(10));
        SessionStore.Resolution second = store.resolve(null);
        clock.advance(Duration.ofSeconds(10));
        // Touch first so second becomes least recently used.
        store.resolve(first.sessionId());
        clock.advance(Duration.ofSeconds(10));

        SessionStore.Resolution third = store.resolve(null);

        assertThat(store.activeCount()).isEqualTo(2);
        assertThat(closedOrder).containsExactly(2);
        assertThat(store.resolve(first.sessionId()).created()).isFalse();
        assertThat(store.resolve(third.sessionId()).created()).isFalse();
        assertThat(store.resolve(second.sessionId()).created()).isTrue();
    }

    @Test
    void closeAll_closesAndRemovesEverySession() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        AtomicInteger closedCount = new AtomicInteger();
        SessionStore store = new SessionStore(
                () -> ElevatorWeb.createSession(5, 1, new InstantMotionScheduler(), closedCount::incrementAndGet),
                Duration.ofMinutes(15),
                10,
                clock);

        store.resolve(null);
        store.resolve(null);

        store.closeAll();

        assertThat(store.activeCount()).isZero();
        assertThat(closedCount.get()).isEqualTo(2);
    }

    @Test
    void scopedScheduler_closeCancelsPendingCallbacksAndIgnoresLaterSchedules() {
        LiveMotionScheduler shared = new LiveMotionScheduler();
        try {
            LiveMotionScheduler.ScopedMotionScheduler scopeA = shared.createScope();
            LiveMotionScheduler.ScopedMotionScheduler scopeB = shared.createScope();

            scopeA.scheduleSpawn(() -> {
            });
            scopeA.scheduleDwell(() -> {
            });
            scopeB.scheduleSpawn(() -> {
            });
            assertThat(scopeA.pendingCount()).isEqualTo(2);
            assertThat(scopeB.pendingCount()).isEqualTo(1);

            scopeA.close();

            assertThat(scopeA.pendingCount()).isZero();
            assertThat(scopeB.pendingCount()).isEqualTo(1);

            scopeA.scheduleFloorAdvance(() -> {
            });
            assertThat(scopeA.pendingCount()).isZero();

            scopeB.close();
            assertThat(scopeB.pendingCount()).isZero();
        } finally {
            shared.shutdown();
        }
    }

    @Test
    void find_unknownOrNullId_returnsEmptyAndCreatesNothing() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        SessionStore store = new SessionStore(
                () -> ElevatorWeb.createSession(5, 1, new InstantMotionScheduler(), () -> {
                }),
                Duration.ofMinutes(10),
                10,
                clock);

        assertThat(store.find(null)).isEmpty();
        assertThat(store.find("missing")).isEmpty();
        assertThat(store.activeCount()).isZero();
    }

    @Test
    void find_knownId_returnsSameSessionAndExtendsLifetime() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        SessionStore store = new SessionStore(
                () -> ElevatorWeb.createSession(5, 1, new InstantMotionScheduler(), () -> {
                }),
                Duration.ofMinutes(5),
                10,
                clock);
        SessionStore.Resolution created = store.resolve(null);

        clock.advance(Duration.ofMinutes(4));
        assertThat(store.find(created.sessionId())).containsSame(created.session());

        clock.advance(Duration.ofMinutes(4));
        assertThat(store.evictIdle()).isZero();
        assertThat(store.activeCount()).isEqualTo(1);
    }
}
