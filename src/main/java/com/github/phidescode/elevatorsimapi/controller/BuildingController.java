package com.github.phidescode.elevatorsimapi.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.github.phidescode.elevatorsimapi.Building;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class BuildingController {

    private Building building;

    // No default building - user must create one first
    public BuildingController() {
        // building starts as null until user creates one
    }

    @PostMapping("/building/create")
    public Building createBuilding(@RequestParam int floors, @RequestParam int elevators) {
        this.building = new Building(floors, elevators);
        return building;
    }

    @GetMapping("/building")
    public Building getBuilding() {
        if (building == null) {
            throw new IllegalStateException("No building has been created yet. Please create a building first.");
        }
        return building;
    }
}
