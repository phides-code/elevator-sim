package com.github.phidescode.elevatorsimapi;

/**
 * Isolated simulation instance for one web visitor: its own {@link Building},
 * {@link ElevatorController}, {@link RiderSpawner}, and cleanup hook invoked
 * when the session is evicted or the server shuts down.
 */
public final class SimulationSession implements AutoCloseable {

    private final Building building;
    private final ElevatorController controller;
    private final RiderSpawner spawner;
    private final Runnable onClose;

    /**
     * @param building   Building state for this visitor.
     * @param controller Controller driving this session's building.
     * @param spawner    Auto-rider spawner for this session's building.
     * @param onClose    Cleanup hook run on {@link #close()} (e.g. cancelling
     *                   scoped scheduler callbacks).
     */
    public SimulationSession(
            Building building,
            ElevatorController controller,
            RiderSpawner spawner,
            Runnable onClose) {
        this.building = building;
        this.controller = controller;
        this.spawner = spawner;
        this.onClose = onClose;
    }

    /**
     * @return This session's building.
     */
    public Building getBuilding() {
        return building;
    }

    /**
     * @return This session's elevator controller.
     */
    public ElevatorController getController() {
        return controller;
    }

    /**
     * @return This session's rider spawner.
     */
    public RiderSpawner getSpawner() {
        return spawner;
    }

    /**
     * @return Serializable snapshot of this session's building and spawner state.
     */
    public BuildingSnapshot snapshot() {
        return BuildingSnapshot.of(building, spawner.isRunning(), spawner.getMaxActiveRiders());
    }

    /**
     * Pauses automatic spawning and releases any session-scoped resources.
     */
    @Override
    public void close() {
        spawner.pause();
        onClose.run();
    }
}
