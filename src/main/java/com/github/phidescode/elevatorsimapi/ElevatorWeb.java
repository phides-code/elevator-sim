package com.github.phidescode.elevatorsimapi;

import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import io.javalin.json.JavalinJackson;

/**
 * Second front door for the sim: HTTP routes over the same
 * {@link ElevatorController} and {@link Building} the CLI uses. Serves a JSON
 * {@link BuildingSnapshot}, static page assets under {@code /public}, and
 * people, hall, and cabin commands. {@link ElevatorSim} is unchanged.
 */
public final class ElevatorWeb {
    private ElevatorWeb() {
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
     * Builds the HTTP app over this building. {@code GET /} serves the HTML
     * shell; {@code /building.css} and compiled {@code /building.js} come from
     * classpath static files ({@code web/building.ts} compiled into
     * {@code target/classes/public} during Maven's {@code process-resources}).
     * {@code GET /state} returns a {@link BuildingSnapshot}. {@code POST /people}
     * calls {@link Building#addPerson}; {@code POST /hall} and {@code POST /cabin}
     * call the controller. Domain {@link IllegalArgumentException}s become HTTP
     * 400 with the exception message. Tests pass an
     * {@link InstantMotionScheduler}; the live main will pass a
     * {@link LiveMotionScheduler}.
     *
     * @param building  Floors and cars to expose.
     * @param scheduler Motion clock shared with the controller (tests tick it).
     * @return A configured Javalin app, not yet started.
     */
    public static Javalin createApp(Building building, MotionScheduler scheduler) {
        ElevatorController controller = new ElevatorController(building, scheduler);
        Javalin app = Javalin.create(config -> {
            config.jsonMapper(new JavalinJackson());
            config.staticFiles.add(staticFiles -> {
                staticFiles.hostedPath = "/";
                staticFiles.directory = "/public";
                staticFiles.location = Location.CLASSPATH;
            });
        });
        app.exception(IllegalArgumentException.class, (error, ctx) -> {
            ctx.status(400).result(error.getMessage());
        });
        return app
                .get("/", ctx -> {
                    try (var html = ElevatorWeb.class.getResourceAsStream("/public/index.html")) {
                        if (html == null) {
                            throw new IllegalStateException("Missing /public/index.html");
                        }
                        ctx.html(new String(html.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                    }
                })
                .get("/state", ctx -> ctx.json(BuildingSnapshot.of(building)))
                .post("/people", ctx -> {
                    PeopleRequest body = ctx.bodyAsClass(PeopleRequest.class);
                    building.addPerson(
                            new FloorNumber(body.start()),
                            new FloorNumber(body.destination()),
                            body.name());
                })
                .post("/hall", ctx -> {
                    HallRequest body = ctx.bodyAsClass(HallRequest.class);
                    controller.handleHallCall(
                            new FloorNumber(body.floor()),
                            body.direction());
                }).post("/cabin", ctx -> {
                    CabinRequest body = ctx.bodyAsClass(CabinRequest.class);
                    controller.pressCabinButton(
                            body.elevator(),
                            new FloorNumber(body.floor()));
                });
    }

    public static void main(String[] args) {
        int floors = args.length > 0 ? Integer.parseInt(args[0]) : 10;
        int elevators = args.length > 1 ? Integer.parseInt(args[1]) : 2;
        Building building = new Building(floors, elevators);
        LiveMotionScheduler scheduler = new LiveMotionScheduler();
        createApp(building, scheduler).start(7070);
        System.out.println("http://localhost:7070/");
    }
}