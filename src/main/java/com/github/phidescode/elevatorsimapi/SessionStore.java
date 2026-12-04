package com.github.phidescode.elevatorsimapi;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.function.Predicate;

/**
 * In-memory registry of isolated {@link SimulationSession}s keyed by opaque
 * session id. Evicts idle sessions after {@code idleTimeout}, caps each client
 * at {@code maxSessionsPerClient} by evicting that client's least-recently-used
 * session, and caps total active sessions at {@code maxSessions} by evicting
 * the least-recently-used session overall.
 */
public final class SessionStore {

    /**
     * Outcome of resolving a cookie id against the store.
     *
     * @param sessionId Opaque session identifier to store in the visitor cookie.
     * @param session   The visitor's simulation session.
     * @param created   {@code true} when a brand-new session was created.
     */
    public record Resolution(String sessionId, SimulationSession session, boolean created) {
    }

    private static final class Entry {
        final SimulationSession session;
        final String clientKey;
        Instant lastAccessed;

        Entry(SimulationSession session, String clientKey, Instant lastAccessed) {
            this.session = session;
            this.clientKey = clientKey;
            this.lastAccessed = lastAccessed;
        }
    }

    private final Supplier<SimulationSession> sessionFactory;
    private final Duration idleTimeout;
    private final int maxSessions;
    private final int maxSessionsPerClient;
    private final Clock clock;
    private final Map<String, Entry> sessions = new HashMap<>();

    /**
     * @param sessionFactory       Factory that builds a fresh isolated session.
     * @param idleTimeout          How long an untouched session stays alive.
     * @param maxSessions          Upper bound on simultaneous live sessions.
     * @param maxSessionsPerClient Upper bound on live sessions owned by one client.
     * @param clock                Time source for idle tracking (injectable for
     *                             tests).
     */
    public SessionStore(
            Supplier<SimulationSession> sessionFactory,
            Duration idleTimeout,
            int maxSessions,
            int maxSessionsPerClient,
            Clock clock) {
        if (idleTimeout.isNegative() || idleTimeout.isZero()) {
            throw new IllegalArgumentException("idleTimeout must be positive.");
        }
        if (maxSessions < 1) {
            throw new IllegalArgumentException("maxSessions must be at least 1.");
        }
        if (maxSessionsPerClient < 1) {
            throw new IllegalArgumentException("maxSessionsPerClient must be at least 1.");
        }
        this.sessionFactory = sessionFactory;
        this.idleTimeout = idleTimeout;
        this.maxSessions = maxSessions;
        this.maxSessionsPerClient = maxSessionsPerClient;
        this.clock = clock;
    }

    /**
     * Returns the existing non-expired session for {@code sessionId}, or creates
     * a new one owned by {@code clientKey} if {@code sessionId} is null, unknown,
     * or expired.
     *
     * @param sessionId Cookie value sent by the visitor, or {@code null}.
     * @param clientKey Identifies the visitor that would own a new session.
     * @return The resolved session and whether it was newly created.
     */
    public synchronized Resolution resolveOrCreate(String sessionId, String clientKey) {
        Optional<SimulationSession> existing = find(sessionId);
        if (existing.isPresent()) {
            return new Resolution(sessionId, existing.get(), false);
        }

        Predicate<Entry> ownedByClient = entry -> entry.clientKey.equals(clientKey);
        if (sessions.values().stream().filter(ownedByClient).count() >= maxSessionsPerClient) {
            evictLeastRecentlyUsedLocked(ownedByClient);
        }

        if (sessions.size() >= maxSessions) {
            evictLeastRecentlyUsedLocked(entry -> true);
        }

        String newId = UUID.randomUUID().toString();
        SimulationSession created = sessionFactory.get();
        sessions.put(newId, new Entry(created, clientKey, clock.instant()));
        return new Resolution(newId, created, true);
    }

    /**
     * Returns the live session for {@code sessionId} and marks it as just used.
     * Never creates a session.
     *
     * @param sessionId Cookie value sent by the visitor, or {@code null}.
     * @return The visitor's session, or empty if the id is null, unknown, or
     *         expired.
     */
    public synchronized Optional<SimulationSession> find(String sessionId) {
        Instant now = clock.instant();
        evictIdleLocked(now);

        Entry entry = sessions.get(sessionId);
        if (entry == null) {
            return Optional.empty();
        }
        entry.lastAccessed = now;
        return Optional.of(entry.session);
    }

    /**
     * Closes and removes every session idle for at least {@code idleTimeout}.
     *
     * @return Number of sessions evicted.
     */
    public synchronized int evictIdle() {
        return evictIdleLocked(clock.instant());
    }

    /**
     * @return Number of currently active sessions in the store.
     */
    public synchronized int activeCount() {
        return sessions.size();
    }

    /**
     * Closes and removes all sessions (e.g. on server shutdown).
     */
    public synchronized void closeAll() {
        sessions.values().forEach(entry -> entry.session.close());
        sessions.clear();
    }

    private int evictIdleLocked(Instant now) {
        Instant cutoff = now.minus(idleTimeout);
        int evicted = 0;
        Iterator<Map.Entry<String, Entry>> iterator = sessions.entrySet().iterator();
        while (iterator.hasNext()) {
            Entry entry = iterator.next().getValue();
            if (!entry.lastAccessed.isAfter(cutoff)) {
                entry.session.close();
                iterator.remove();
                evicted++;
            }
        }
        return evicted;
    }

    private void evictLeastRecentlyUsedLocked(Predicate<Entry> scope) {
        sessions.entrySet().stream()
                .filter(entry -> scope.test(entry.getValue()))
                .min(Comparator.comparing(entry -> entry.getValue().lastAccessed))
                .ifPresent(oldest -> {
                    oldest.getValue().session.close();
                    sessions.remove(oldest.getKey());
                });
    }
}
