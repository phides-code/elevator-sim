package com.github.phidescode.elevatorsimapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.javalin.Javalin;
import io.javalin.testtools.JavalinTest;
import io.javalin.testtools.TestConfig;

public class ElevatorWebTest {
    @Test
    void getState_returnsBuildingSnapshot() {
        Building building = new Building(3, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        Javalin app = ElevatorWeb.createApp(building, scheduler);

        JavalinTest.test(app, (server, client) -> {
            var response = client.get("/state");

            assertThat(response.code()).isEqualTo(200);
            BuildingSnapshot actual = new ObjectMapper()
                    .readValue(response.body().string(), BuildingSnapshot.class);
            assertThat(actual).isEqualTo(
                    BuildingSnapshot.of(building, false, ElevatorWeb.DEFAULT_MAX_ACTIVE_RIDERS));
        });
    }

    @Test
    void postPeople_placesPersonOnStartFloor() {
        Building building = new Building(7, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        Javalin app = ElevatorWeb.createApp(building, scheduler);

        JavalinTest.test(app, (server, client) -> {
            var post = client.post("/people", """
                    {"name":"Alice","start":"3","destination":"7"}
                    """);
            assertThat(post.code()).isEqualTo(200);

            BuildingSnapshot snapshot = new ObjectMapper()
                    .readValue(client.get("/state").body().string(), BuildingSnapshot.class);
            FloorSnapshot floor3 = snapshot.floors().stream()
                    .filter(floor -> floor.number().equals("3"))
                    .findFirst().orElseThrow();
            assertThat(floor3.people())
                    .containsExactly(new PersonSnapshot("Alice", "7", false));
        });
    }

    @Test
    void postHall_thenTicks_personBoardsWithoutAddingDestination() {
        Building building = new Building(7, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        Javalin app = ElevatorWeb.createApp(building, scheduler);

        JavalinTest.test(app, (server, client) -> {
            client.post("/people", """
                    {"name":"Alice","start":"3","destination":"7"}
                    """);
            var hall = client.post("/hall", """
                    {"floor":"3","direction":"UP"}
                    """);
            assertThat(hall.code()).isEqualTo(200);

            scheduler.tickFloorAdvance();
            scheduler.tickFloorAdvance();

            BuildingSnapshot snapshot = new ObjectMapper()
                    .readValue(client.get("/state").body().string(), BuildingSnapshot.class);
            CarSnapshot car = snapshot.cars().getFirst();
            assertThat(car.floor()).isEqualTo("3");
            assertThat(car.people())
                    .containsExactly(new PersonSnapshot("Alice", "7", false));
            assertThat(car.nextStop()).isNull();
            assertThat(car.cabinButtons()).isEmpty();

            FloorSnapshot floor3 = snapshot.floors().stream()
                    .filter(floor -> floor.number().equals("3"))
                    .findFirst().orElseThrow();
            assertThat(floor3.people()).isEmpty();
        });
    }

    @Test
    void postCabin_thenTicks_riderArrivesOnDestinationFloor() {
        Building building = new Building(7, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        Javalin app = ElevatorWeb.createApp(building, scheduler);

        JavalinTest.test(app, (server, client) -> {
            client.post("/people", """
                    {"name":"Alice","start":"3","destination":"7"}
                    """);
            client.post("/hall", """
                    {"floor":"3","direction":"UP"}
                    """);
            scheduler.tickFloorAdvance();
            scheduler.tickFloorAdvance();

            var cabin = client.post("/cabin", """
                    {"elevator":1,"floor":"7"}
                    """);
            assertThat(cabin.code()).isEqualTo(200);

            scheduler.tickDwell();
            for (int step = 0; step < 4; step++) {
                scheduler.tickFloorAdvance();
            }

            BuildingSnapshot snapshot = new ObjectMapper()
                    .readValue(client.get("/state").body().string(), BuildingSnapshot.class);
            FloorSnapshot floor7 = snapshot.floors().stream()
                    .filter(floor -> floor.number().equals("7"))
                    .findFirst().orElseThrow();
            assertThat(floor7.people())
                    .containsExactly(new PersonSnapshot("Alice", "7", true));
            assertThat(snapshot.cars().getFirst().people()).isEmpty();
            assertThat(snapshot.cars().getFirst().floor()).isEqualTo("7");
        });
    }

    @Test
    void postPeople_sameStartAndDestination_returns400() {
        Building building = new Building(7, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        Javalin app = ElevatorWeb.createApp(building, scheduler);

        JavalinTest.test(app, (server, client) -> {
            var post = client.post("/people", """
                    {"name":"Alice","start":"3","destination":"3"}
                    """);

            assertThat(post.code()).isEqualTo(400);
            assertThat(post.body().string())
                    .contains("Start and destination must be different.");
            assertThat(BuildingSnapshot.of(building).floors())
                    .flatExtracting(FloorSnapshot::people)
                    .isEmpty();
        });
    }

    @Test
    void getRoot_returnsHtmlShell() {
        Building building = new Building(3, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        Javalin app = ElevatorWeb.createApp(building, scheduler);

        JavalinTest.test(app, (server, client) -> {
            var response = client.get("/");

            assertThat(response.code()).isEqualTo(200);
            assertThat(response.headers().get("Content-Type"))
                    .anyMatch(value -> value.contains("text/html"));
            assertThat(response.body().string())
                    .contains("<div id=\"building\"></div>");
        });
    }

    @Test
    void getScript_returnsCompiledBuildingJs() {
        Building building = new Building(3, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        Javalin app = ElevatorWeb.createApp(building, scheduler);

        JavalinTest.test(app, (server, client) -> {
            var response = client.get("/building.js");

            assertThat(response.code()).isEqualTo(200);
            assertThat(response.headers().get("Content-Type"))
                    .anyMatch(value -> value.contains("javascript"));
            assertThat(response.body().string()).contains("/state");
        });
    }

    @Test
    void postSpawnerRunningTrue_startsSpawningAndShowsState() {
        Building building = new Building(5, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        NameSource names = new NameSource(List.of("Alice"), new Random(1));
        RiderSpawner spawner = new RiderSpawner(building, scheduler, names, new Random(1), 4);
        Javalin app = ElevatorWeb.createApp(building, scheduler, spawner);

        JavalinTest.test(app, (server, client) -> {
            var post = client.post("/spawner", """
                    {"running":true}
                    """);
            assertThat(post.code()).isEqualTo(200);

            BuildingSnapshot started = new ObjectMapper()
                    .readValue(client.get("/state").body().string(), BuildingSnapshot.class);
            assertThat(started.spawning()).isTrue();
            assertThat(started.maxActiveRiders()).isEqualTo(4);

            scheduler.tickSpawn();

            BuildingSnapshot afterTick = new ObjectMapper()
                    .readValue(client.get("/state").body().string(), BuildingSnapshot.class);
            assertThat(afterTick.floors())
                    .flatExtracting(FloorSnapshot::people)
                    .hasSize(1)
                    .extracting(PersonSnapshot::name)
                    .containsExactly("Alice");
        });
    }

    @Test
    void postSpawnerRunningFalse_pausesSpawningAndStopsTicks() {
        Building building = new Building(5, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        NameSource names = new NameSource(List.of("Alice"), new Random(1));
        RiderSpawner spawner = new RiderSpawner(building, scheduler, names, new Random(1), 4);
        Javalin app = ElevatorWeb.createApp(building, scheduler, spawner);

        JavalinTest.test(app, (server, client) -> {
            client.post("/spawner", """
                    {"running":true}
                    """);

            var pause = client.post("/spawner", """
                    {"running":false}
                    """);
            assertThat(pause.code()).isEqualTo(200);

            BuildingSnapshot paused = new ObjectMapper()
                    .readValue(client.get("/state").body().string(), BuildingSnapshot.class);
            assertThat(paused.spawning()).isFalse();

            scheduler.tickSpawn();

            BuildingSnapshot afterTick = new ObjectMapper()
                    .readValue(client.get("/state").body().string(), BuildingSnapshot.class);
            assertThat(afterTick.floors())
                    .flatExtracting(FloorSnapshot::people)
                    .isEmpty();
        });
    }

    @Test
    void resolvePort_defaultsWhenUnsetOrBlank_andParsesValidPort() {
        assertThat(ElevatorWeb.resolvePort(null)).isEqualTo(ElevatorWeb.DEFAULT_PORT);
        assertThat(ElevatorWeb.resolvePort("   ")).isEqualTo(ElevatorWeb.DEFAULT_PORT);
        assertThat(ElevatorWeb.resolvePort(" 8080 ")).isEqualTo(8080);
    }

    @Test
    void resolvePort_rejectsInvalidOrOutOfRangePort() {
        assertThatThrownBy(() -> ElevatorWeb.resolvePort("abc"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid PORT");
        assertThatThrownBy(() -> ElevatorWeb.resolvePort("0"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("out of range");
        assertThatThrownBy(() -> ElevatorWeb.resolvePort("70000"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("out of range");
    }

    @Test
    void multiSession_isolatesBuildingsPerVisitorCookie() {
        SessionStore sessions = new SessionStore(
                () -> ElevatorWeb.createSession(5, 1, new InstantMotionScheduler(), () -> {
                }),
                Duration.ofMinutes(15),
                10,
                10,
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
        Javalin app = ElevatorWeb.createApp(sessions);
        TestConfig cookieless = new TestConfig(true, true, java.net.http.HttpClient.newHttpClient());

        JavalinTest.test(app, cookieless, (server, client) -> {
            var rootA = client.get("/");
            var rootB = client.get("/");
            String setCookieA = rootA.headers().get("Set-Cookie").getFirst();
            String setCookieB = rootB.headers().get("Set-Cookie").getFirst();
            assertThat(setCookieA).contains(ElevatorWeb.SESSION_COOKIE + "=", "HttpOnly", "SameSite=Lax");
            assertThat(setCookieB).contains(ElevatorWeb.SESSION_COOKIE + "=");

            String cookieA = setCookieA.split(";", 2)[0];
            String cookieB = setCookieB.split(";", 2)[0];
            assertThat(cookieA).isNotEqualTo(cookieB);
            assertThat(sessions.activeCount()).isEqualTo(2);

            // Visitor A adds a rider, presses hall call, and starts spawning.
            client.post("/people", """
                    {"name":"Alice","start":"3","destination":"5"}
                    """, req -> req.header("Cookie", cookieA));
            client.post("/hall", """
                    {"floor":"3","direction":"UP"}
                    """, req -> req.header("Cookie", cookieA));
            client.post("/spawner", """
                    {"running":true}
                    """, req -> req.header("Cookie", cookieA));

            // Subsequent request with Visitor A's cookie reuses the session (no new
            // Set-Cookie).
            var stateAResponse = client.get("/state", req -> req.header("Cookie", cookieA));
            assertThat(stateAResponse.headers().get("Set-Cookie")).isNull();
            BuildingSnapshot stateA = new ObjectMapper()
                    .readValue(stateAResponse.body().string(), BuildingSnapshot.class);
            assertThat(stateA.spawning()).isTrue();
            assertThat(stateA.floors())
                    .flatExtracting(FloorSnapshot::people)
                    .extracting(PersonSnapshot::name)
                    .containsExactly("Alice");

            // Visitor B's building is completely untouched.
            var stateBResponse = client.get("/state", req -> req.header("Cookie", cookieB));
            assertThat(stateBResponse.headers().get("Set-Cookie")).isNull();
            BuildingSnapshot stateB = new ObjectMapper()
                    .readValue(stateBResponse.body().string(), BuildingSnapshot.class);
            assertThat(stateB.spawning()).isFalse();
            assertThat(stateB.floors())
                    .flatExtracting(FloorSnapshot::people)
                    .isEmpty();
            assertThat(stateB.floors())
                    .allSatisfy(floor -> {
                        assertThat(floor.upPressed()).isFalse();
                        assertThat(floor.downPressed()).isFalse();
                    });
        });
    }

    @Test
    void multiSession_healthCheckDoesNotCreateSession() {
        SessionStore sessions = new SessionStore(
                () -> ElevatorWeb.createSession(5, 1, new InstantMotionScheduler(), () -> {
                }),
                Duration.ofMinutes(15),
                10,
                10,
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
        Javalin app = ElevatorWeb.createApp(sessions);

        JavalinTest.test(app, (server, client) -> {
            var response = client.get("/health");

            assertThat(response.code()).isEqualTo(200);
            assertThat(response.body().string()).isEqualTo("ok");
            assertThat(response.headers().get("Set-Cookie")).isNull();
            assertThat(sessions.activeCount()).isZero();
        });
    }

    @Test
    void multiSession_apiWithoutValidCookie_returns401AndCreatesNothing() {
        SessionStore sessions = new SessionStore(
                () -> ElevatorWeb.createSession(5, 1, new InstantMotionScheduler(), () -> {
                }),
                Duration.ofMinutes(15),
                10,
                10,
                Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
        Javalin app = ElevatorWeb.createApp(sessions);
        TestConfig cookieless = new TestConfig(true, true, java.net.http.HttpClient.newHttpClient());

        JavalinTest.test(app, cookieless, (server, client) -> {
            var state = client.get("/state");
            var hall = client.post("/hall", """
                    {"floor":"3","direction":"UP"}
                    """, req -> req.header("Cookie", ElevatorWeb.SESSION_COOKIE + "=bogus"));

            assertThat(state.code()).isEqualTo(401);
            assertThat(state.headers().get("Set-Cookie")).isNull();
            assertThat(hall.code()).isEqualTo(401);
            assertThat(hall.headers().get("Set-Cookie")).isNull();
            assertThat(sessions.activeCount()).isZero();
        });
    }

    @Test
    void multiSession_sixthPageLoadFromSameForwardedIp_evictsOnlyThatIpsOldestSession() {
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-01-01T00:00:00Z"));
        Clock clock = new Clock() {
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
                return now.get();
            }
        };
        SessionStore sessions = new SessionStore(
                () -> ElevatorWeb.createSession(5, 1, new InstantMotionScheduler(), () -> {
                }),
                Duration.ofMinutes(15),
                10,
                5,
                clock);
        Javalin app = ElevatorWeb.createApp(sessions);
        TestConfig cookieless = new TestConfig(true, true, java.net.http.HttpClient.newHttpClient());

        JavalinTest.test(app, cookieless, (server, client) -> {
            var bystanderRoot = client.get("/", req -> req.header("X-Forwarded-For", "198.51.100.9"));
            String bystanderCookie = bystanderRoot.headers().get("Set-Cookie").getFirst().split(";", 2)[0];

            List<String> flooderCookies = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                now.updateAndGet(t -> t.plusSeconds(1));
                var root = client.get("/", req -> req.header("X-Forwarded-For", "203.0.113.7, 10.0.0.1"));
                flooderCookies.add(root.headers().get("Set-Cookie").getFirst().split(";", 2)[0]);
            }

            assertThat(sessions.activeCount()).isEqualTo(6);
            assertThat(client.get("/state", req -> req.header("Cookie", flooderCookies.getFirst())).code())
                    .isEqualTo(401);
            assertThat(client.get("/state", req -> req.header("Cookie", bystanderCookie)).code())
                    .isEqualTo(200);
        });
    }

    @Test
    void postHall_absentTerminalButton_returns400AndLeavesCarsIdle() {
        Building building = new Building(4, 1);
        InstantMotionScheduler scheduler = new InstantMotionScheduler();
        Javalin app = ElevatorWeb.createApp(building, scheduler);

        JavalinTest.test(app, (server, client) -> {
            var topUp = client.post("/hall", """
                    {"floor":"4","direction":"UP"}
                    """);
            var bottomDown = client.post("/hall", """
                    {"floor":"1","direction":"DOWN"}
                    """);

            assertThat(topUp.code()).isEqualTo(400);
            assertThat(topUp.body().string()).contains("UP");
            assertThat(bottomDown.code()).isEqualTo(400);
            assertThat(bottomDown.body().string()).contains("DOWN");

            CarSnapshot car = BuildingSnapshot.of(building).cars().getFirst();
            assertThat(car.status()).isEqualTo(ElevatorStatus.IDLE);
            assertThat(car.doors()).isEqualTo(DoorStatus.DOORS_SHUT);
        });
    }
}