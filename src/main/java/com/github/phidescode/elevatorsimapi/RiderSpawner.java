package com.github.phidescode.elevatorsimapi;

import java.util.List;
import java.util.Random;

/**
 * Generates riders on random floors with distinct random destinations and
 * places them in a {@link Building}. Does not press hall or cabin buttons.
 */
public class RiderSpawner {

    private final Building building;
    private final MotionScheduler scheduler;
    private final NameSource nameSource;
    private final Random random;
    private final int maxActiveRiders;
    private boolean running;
    private boolean tickScheduled;

    /**
     * @param building        Building to place spawned riders into.
     * @param scheduler       Clock used when auto-spawning is active.
     * @param nameSource      Supplies display names for new riders.
     * @param random          Random source for start and destination floors.
     * @param maxActiveRiders Maximum unarrived riders allowed in the building at
     *                        once.
     */
    public RiderSpawner(
            Building building,
            MotionScheduler scheduler,
            NameSource nameSource,
            Random random,
            int maxActiveRiders) {
        this.building = building;
        this.scheduler = scheduler;
        this.nameSource = nameSource;
        this.random = random;
        this.maxActiveRiders = maxActiveRiders;
    }

    /**
     * Places one rider on a random floor with a strictly different destination
     * floor, unless active (unarrived) riders across floors and cars have already
     * reached {@code maxActiveRiders}.
     */
    public void spawnOne() {
        if (countActiveRiders() >= maxActiveRiders) {
            return;
        }

        List<Floor> floors = building.getFloors();
        int startIndex = random.nextInt(floors.size());
        int destOffset = random.nextInt(floors.size() - 1);
        int destIndex = destOffset >= startIndex ? destOffset + 1 : destOffset;

        FloorNumber start = floors.get(startIndex).getFloorNumber();
        FloorNumber destination = floors.get(destIndex).getFloorNumber();
        building.addPerson(start, destination, nameSource.nextName());
    }

    /**
     * @return {@code true} while automatic spawning is active.
     */
    public synchronized boolean isRunning() {
        return running;
    }

    /**
     * Starts automatic spawning on {@link MotionScheduler}. Safe to call when
     * already running or before a previously paused tick fires: at most one
     * tick chain is kept in flight.
     */
    public synchronized void start() {
        running = true;
        if (!tickScheduled) {
            tickScheduled = true;
            scheduler.scheduleSpawn(this::onSpawnTick);
        }
    }

    /**
     * Pauses automatic spawning. Any in-flight tick will see
     * {@code running == false} and stop without spawning or rescheduling.
     * Does not affect elevator motion.
     */
    public synchronized void pause() {
        running = false;
    }

    /**
     * @return Maximum unarrived riders allowed in the building at once.
     */
    public int getMaxActiveRiders() {
        return maxActiveRiders;
    }

    private synchronized void onSpawnTick() {
        tickScheduled = false;
        if (!running) {
            return;
        }
        spawnOne();
        tickScheduled = true;
        scheduler.scheduleSpawn(this::onSpawnTick);
    }

    private long countActiveRiders() {
        long onFloors = building.getFloors().stream()
                .flatMap(floor -> floor.getPeople().stream())
                .filter(person -> !person.hasArrived())
                .count();
        long inCars = building.getElevators().stream()
                .flatMap(car -> car.getPeople().stream())
                .count();
        return onFloors + inCars;
    }
}