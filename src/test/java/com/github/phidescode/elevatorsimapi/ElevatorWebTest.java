package com.github.phidescode.elevatorsimapi;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

import io.javalin.Javalin;
import io.javalin.testtools.JavalinTest;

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
            assertThat(actual).isEqualTo(BuildingSnapshot.of(building));
        });
    }
}