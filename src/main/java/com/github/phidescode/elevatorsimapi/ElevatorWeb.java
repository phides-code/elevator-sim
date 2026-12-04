package com.github.phidescode.elevatorsimapi;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.Cookie;
import io.javalin.http.SameSite;
import io.javalin.http.UnauthorizedResponse;
import io.javalin.http.staticfiles.Location;
import io.javalin.json.JavalinJackson;

/**
 * Second front door for the sim: HTTP routes over the same
 * {@link ElevatorController} and {@link Building} the CLI uses. Serves a JSON
 * {@link BuildingSnapshot}, static page assets under {@code /public}, and
 * people, hall, cabin, and spawner commands. In multi-user mode
 * ({@link #createApp(SessionStore)}), each browser session receives its own
 * isolated {@link SimulationSession}. {@link ElevatorSim} is unchanged.
 */
public final class ElevatorWeb {

    static final int DEFAULT_PORT = 7070;
    static final int DEFAULT_FLOORS = 6;
    static final int DEFAULT_ELEVATORS = 3;
    static final int DEFAULT_MAX_ACTIVE_RIDERS = 6;
    static final String SESSION_COOKIE = "sim_session";
    static final Duration DEFAULT_SESSION_IDLE_TIMEOUT = Duration.ofMinutes(15);
    static final int DEFAULT_MAX_SESSIONS = 200;
    static final int DEFAULT_MAX_SESSIONS_PER_CLIENT = 5;
    private static final long EVICTION_SWEEP_SECONDS = 60;

    private static final List<String> DEFAULT_NAMES = List.of(
            "Alice", "Bob", "Carol", "Diego", "Elena", "Frank", "Grace", "Hector",
            "Iris", "Jonas", "Kira", "Liam", "Noah", "Olga", "Priya", "Quinn",
            "Rosa", "Sam", "Tara", "Uma", "Victor", "Wendy", "Xavier", "Yara",
            "Zane", "Ben", "Chloe", "Dan", "Eva", "Finn", "Gina", "Hugo",
            "Ivy", "Jack", "Leo");

    private ElevatorWeb() {
    }

    /** Body for {@code POST /spawner}: whether auto-spawning should run. */
    record SpawnerRequest(boolean running) {
    }

    /** Body for {@code POST /people}: name and trip floors as strings. */
    record PeopleRequest(String name, String start, String destination) {
    }

    /** Body for {@code POST /hall}: floor string and travel direction. */
    record HallRequest(String floor, DirectionIndicator direction) {
    }

    /** Body for {@code POST /cabin}: car id and destination floor string. */
    record CabinRequest(int elevator, String floor) {
    }

    /**
     * Builds a single-building HTTP app with a default paused
     * {@link RiderSpawner} (cap {@value #DEFAULT_MAX_ACTIVE_RIDERS}).
     *
     * @param building  Floors and cars to expose.
     * @param scheduler Motion clock shared with the controller and spawner.
     * @return A configured Javalin app, not yet started.
     */
    public static Javalin createApp(Building building, MotionScheduler scheduler) {
        return createApp(building, scheduler, defaultSpawner(building, scheduler));
    }

    /**
     * Builds a single-building HTTP app with an injected {@link RiderSpawner}.
     * Useful for deterministic route tests with {@link InstantMotionScheduler}.
     *
     * @param building  Floors and cars to expose.
     * @param scheduler Motion clock shared with the controller (tests tick it).
     * @param spawner   Auto-rider spawner controlled by {@code POST /spawner}.
     * @return A configured Javalin app, not yet started.
     */
    public static Javalin createApp(Building building, MotionScheduler scheduler, RiderSpawner spawner) {
        SimulationSession singleSession = new SimulationSession(
                building,
                new ElevatorController(building, scheduler),
                spawner,
                () -> {
                });
        return createApp(ctx -> singleSession, ctx -> singleSession);
    }

    /**
     * Builds a multi-user HTTP app backed by {@code sessions}. {@code GET /}
     * resolves or creates an isolated {@link SimulationSession} tracked via an
     * {@code HttpOnly} {@value #SESSION_COOKIE} cookie; API routes require a
     * valid cookie and return {@code 401} otherwise. {@code GET /health}
     * responds without allocating a session.
     *
     * @param sessions Registry managing per-visitor simulation lifecycles.
     * @return A configured Javalin app, not yet started.
     */
    public static Javalin createApp(SessionStore sessions) {
        return createApp(
                ctx -> resolveFromCookie(ctx, sessions),
                ctx -> sessions.find(ctx.cookie(SESSION_COOKIE))
                        .orElseThrow(UnauthorizedResponse::new));
    }

    /**
     * Creates a fresh isolated {@link SimulationSession} with the given floor
     * and car counts and default paused {@link RiderSpawner}.
     *
     * @param floors    Number of floors in the building.
     * @param elevators Number of elevator cars in the building.
     * @param scheduler Motion clock for this session.
     * @param onClose   Cleanup hook run when the session is evicted.
     * @return A new simulation session.
     */
    public static SimulationSession createSession(
            int floors,
            int elevators,
            MotionScheduler scheduler,
            Runnable onClose) {
        Building building = new Building(floors, elevators);
        ElevatorController controller = new ElevatorController(building, scheduler);
        RiderSpawner spawner = defaultSpawner(building, scheduler);
        return new SimulationSession(building, controller, spawner, onClose);
    }

    private static RiderSpawner defaultSpawner(Building building, MotionScheduler scheduler) {
        Random random = new Random();
        return new RiderSpawner(
                building,
                scheduler,
                new NameSource(DEFAULT_NAMES, random),
                random,
                DEFAULT_MAX_ACTIVE_RIDERS);
    }

    private static SimulationSession resolveFromCookie(Context ctx, SessionStore sessions) {
        SessionStore.Resolution resolved = sessions.resolveOrCreate(
                ctx.cookie(SESSION_COOKIE), clientKey(ctx));
        if (resolved.created()) {
            Cookie cookie = new Cookie(SESSION_COOKIE, resolved.sessionId());
            cookie.setPath("/");
            cookie.setHttpOnly(true);
            cookie.setSameSite(SameSite.LAX);
            boolean https = "https".equalsIgnoreCase(ctx.header("X-Forwarded-Proto"))
                    || "https".equalsIgnoreCase(ctx.scheme());
            cookie.setSecure(https);
            ctx.cookie(cookie);
        }
        return resolved.session();
    }

    // Trusted only because port 7070 is published on 127.0.0.1 and Caddy replaces
    // any incoming X-Forwarded-For.
    private static String clientKey(Context ctx) {
        String forwarded = ctx.header("X-Forwarded-For");
        if (forwarded != null) {
            int comma = forwarded.indexOf(',');
            String first = (comma >= 0 ? forwarded.substring(0, comma) : forwarded).trim();
            if (!first.isEmpty()) {
                return first;
            }
        }
        return ctx.ip();
    }

    private static Javalin createApp(
            Function<Context, SimulationSession> pageSession,
            Function<Context, SimulationSession> apiSession) {
        return Javalin.create(config -> {
            config.jsonMapper(new JavalinJackson());
            config.staticFiles.add(staticFiles -> {
                staticFiles.hostedPath = "/";
                staticFiles.directory = "/public";
                staticFiles.location = Location.CLASSPATH;
                staticFiles.skipFileFunction = req -> "/".equals(req.getRequestURI());
            });
            config.routes
                    .exception(IllegalArgumentException.class, (error, ctx) -> {
                        ctx.status(400).result(error.getMessage());
                    })
                    .get("/health", ctx -> ctx.result("ok"))
                    .get("/", ctx -> {
                        pageSession.apply(ctx);
                        try (var html = ElevatorWeb.class.getResourceAsStream("/public/index.html")) {
                            if (html == null) {
                                throw new IllegalStateException("Missing /public/index.html");
                            }
                            ctx.html(new String(html.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                        }
                    })
                    .get("/state", ctx -> ctx.json(apiSession.apply(ctx).snapshot()))
                    .post("/people", ctx -> {
                        SimulationSession session = apiSession.apply(ctx);
                        PeopleRequest body = ctx.bodyAsClass(PeopleRequest.class);
                        session.getBuilding().addPerson(
                                new FloorNumber(body.start()),
                                new FloorNumber(body.destination()),
                                body.name());
                    })
                    .post("/hall", ctx -> {
                        SimulationSession session = apiSession.apply(ctx);
                        HallRequest body = ctx.bodyAsClass(HallRequest.class);
                        session.getController().handleHallCall(
                                new FloorNumber(body.floor()),
                                body.direction());
                    })
                    .post("/cabin", ctx -> {
                        SimulationSession session = apiSession.apply(ctx);
                        CabinRequest body = ctx.bodyAsClass(CabinRequest.class);
                        session.getController().pressCabinButton(
                                body.elevator(),
                                new FloorNumber(body.floor()));
                    })
                    .post("/spawner", ctx -> {
                        SimulationSession session = apiSession.apply(ctx);
                        SpawnerRequest body = ctx.bodyAsClass(SpawnerRequest.class);
                        if (body.running()) {
                            session.getSpawner().start();
                        } else {
                            session.getSpawner().pause();
                        }
                    });
        });
    }

    /**
     * Resolves the listening port from an environment value, defaulting to
     * {@value #DEFAULT_PORT} when unset or blank.
     *
     * @param envPort Value of the {@code PORT} environment variable, or
     *                {@code null}.
     * @return Valid port number ({@code 1}–{@code 65535}).
     * @throws IllegalArgumentException if non-blank and not a valid port number.
     */
    static int resolvePort(String envPort) {
        if (envPort == null || envPort.isBlank()) {
            return DEFAULT_PORT;
        }
        int port;
        try {
            port = Integer.parseInt(envPort.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid PORT: " + envPort, e);
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("PORT out of range (1-65535): " + port);
        }
        return port;
    }

    /**
     * Starts the multi-user web simulation on {@code PORT} (default
     * {@value #DEFAULT_PORT}) backed by a shared {@link LiveMotionScheduler} and
     * per-visitor {@link SessionStore}.
     *
     * @param args Optional {@code args[0]} = floor count (default
     *             {@value #DEFAULT_FLOORS}), {@code args[1]} = elevator count
     *             (default {@value #DEFAULT_ELEVATORS}).
     */
    public static void main(String[] args) {
        int floors = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_FLOORS;
        int elevators = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_ELEVATORS;
        int port = resolvePort(System.getenv("PORT"));

        LiveMotionScheduler scheduler = new LiveMotionScheduler();
        SessionStore sessions = new SessionStore(
                () -> {
                    LiveMotionScheduler.ScopedMotionScheduler scope = scheduler.createScope();
                    return createSession(floors, elevators, scope, scope::close);
                },
                DEFAULT_SESSION_IDLE_TIMEOUT,
                DEFAULT_MAX_SESSIONS,
                DEFAULT_MAX_SESSIONS_PER_CLIENT,
                Clock.systemUTC());
        scheduler.schedulePeriodic(sessions::evictIdle, EVICTION_SWEEP_SECONDS);

        Javalin app = createApp(sessions);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            sessions.closeAll();
            scheduler.shutdown();
            app.stop();
        }, "elevator-shutdown"));
        app.start(port);
        System.out.println("http://localhost:" + port + "/");
    }
}