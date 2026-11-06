package com.github.phidescode.elevatorsimapi;

import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;

public final class ElevatorWeb {
    private ElevatorWeb() {
    }

    /**
     * Builds the HTTP app over this building. Tests pass an
     * {@link InstantMotionScheduler}; the live main will pass a
     * {@link LiveMotionScheduler}.
     */
    public static Javalin createApp(Building building, MotionScheduler scheduler) {
        return Javalin.create(config -> config.jsonMapper(new JavalinJackson()))
                .get("/state", ctx -> ctx.json(BuildingSnapshot.of(building)));
    }
}