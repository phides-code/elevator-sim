package com.github.phidescode.elevatorsimapi;

import java.io.IOException;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.InfoCmp;

/**
 * Interactive terminal UI for the elevator simulation. Parses user commands,
 * updates the {@link Building}, and refreshes status on a fixed interval.
 *
 * <p>
 * Usage: {@code java ElevatorSim <number_of_floors> <number_of_elevators>}
 */
public class ElevatorSim {

    /** Interval between status redraws, in milliseconds. */
    public static final int MILLIS = 500;

    /** Message shown when CLI arguments are missing. */
    public static final String INVALID_ARGUMENTS = "Usage: java ElevatorSim <number_of_floors> <number_of_elevators>";

    /** Example invocation shown with usage errors. */
    public static final String EXAMPLE_USAGE = "Example: java ElevatorSim 10 3";

    /** Message shown when floors/elevators args are not integers. */
    public static final String INVALID_NUMBER_FORMAT = "Error: Invalid number format. Please provide valid integers.";

    private static volatile boolean running = true;

    private static Building building;
    private static ElevatorController controller;
    private static final Pattern ELEVATOR_BUTTON_PATTERN = Pattern.compile("^e(\\d+)f(\\d+)$");
    private static final Pattern CALL_BUTTON_PATTERN = Pattern.compile("^([ud])(\\d+)$");
    private static final Pattern PERSON_PATTERN = Pattern.compile("^p(\\d+)d(\\d+)$");

    private static final NameSource nameSource = new NameSource(
            List.of("Alice", "Bob", "Carol", "Diego", "Elena", "Frank"),
            new Random());

    private static Terminal terminal;
    private static ScheduledExecutorService statusScheduler;
    private static LiveMotionScheduler motionScheduler;
    private static final int MAX_MESSAGES = 5;
    private static final List<String> lastMessages = new LinkedList<>();

    /**
     * Starts the simulation: builds the building from args, runs the input loop,
     * and shuts down cleanly on quit or error.
     *
     * @param args {@code args[0]} = floor count, {@code args[1]} = elevator count
     * @throws Exception if the terminal cannot be opened or closed
     */
    public static void main(String[] args) throws Exception {

        terminal = TerminalBuilder.terminal();
        String errorMessage = "";

        if (args.length < 2) {
            errorMessage = INVALID_ARGUMENTS + "\n" + EXAMPLE_USAGE;
            shutdownSim(errorMessage);
            return;
        }

        try {
            int floors = Integer.parseInt(args[0]);
            int elevators = Integer.parseInt(args[1]);
            building = new Building(floors, elevators);

            motionScheduler = new LiveMotionScheduler();
            controller = new ElevatorController(building, motionScheduler);

            initTerminal();
            startStatusThread();
            mainLoop();
        } catch (NumberFormatException e) {
            errorMessage = INVALID_NUMBER_FORMAT + "\n" + EXAMPLE_USAGE;
        } catch (IllegalArgumentException e) {
            errorMessage = "Error: " + e.getMessage();
        } finally {
            shutdownSim(errorMessage);
        }
    }

    /**
     * Stops the status scheduler, prints an exit message, and closes the terminal.
     *
     * @param errorMessage Optional error text to show before exiting (may be empty)
     * @throws IOException if the terminal fails to close
     */
    private static void shutdownSim(String errorMessage) throws IOException {
        if (statusScheduler != null) {
            statusScheduler.shutdownNow();
        }
        if (motionScheduler != null) {
            motionScheduler.shutdown();
        }
        terminal.puts(InfoCmp.Capability.clear_screen);
        terminal.writer().println(errorMessage + "\nExiting...");
        terminal.flush();
        terminal.close();
    }

    /**
     * Starts a daemon scheduler that redraws the status section every
     * {@link #MILLIS}.
     */
    private static void startStatusThread() {
        statusScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "elevator-status");
            t.setDaemon(true);
            return t;
        });
        statusScheduler.scheduleAtFixedRate(
                ElevatorSim::loadStatusSection, 0, MILLIS, TimeUnit.MILLISECONDS);
    }

    /**
     * Reads lines from the user until quit or Ctrl-C. Keeps the prompt on the
     * first terminal line.
     */
    private static void mainLoop() {
        LineReader reader = LineReaderBuilder.builder()
                .terminal(terminal)
                .option(LineReader.Option.CASE_INSENSITIVE, true)
                .build();

        // Input loop: keep prompt fixed on first line
        while (running) {
            try {
                // Move cursor to prompt line, clear to end, and reprint it
                initTerminal();

                String line = reader.readLine();
                processInput(line.toLowerCase().trim());

            } catch (UserInterruptException e) {
                // This happens when user presses Ctrl-C
                running = false;
            }
        }
    }

    /**
     * Dispatches a single command line to the matching handler, or records an
     * invalid-command message. Recognizes quit, elevator buttons ({@code e2f5}),
     * call buttons ({@code u2}/{@code d4}), and people ({@code p2d7}).
     *
     * @param input Normalized (lowercased, trimmed) user input
     */
    private static void processInput(String input) {
        if (input == null || input.trim().equals("quit") || input.trim().equals("q")) {
            running = false;
            return;
        }

        Matcher elevatorButtonCommand = ELEVATOR_BUTTON_PATTERN.matcher(input);
        if (elevatorButtonCommand.matches()) {
            handleElevatorButtonCommand(elevatorButtonCommand);
            return;
        }

        Matcher callButtonCommand = CALL_BUTTON_PATTERN.matcher(input);
        if (callButtonCommand.matches()) {
            handleCallButtonCommand(callButtonCommand);
            return;
        }

        Matcher personCommand = PERSON_PATTERN.matcher(input);
        if (personCommand.matches()) {
            handlePersonCommand(personCommand);
            return;
        }

        addMessage("Error: Invalid command.");
    }

    /**
     * Presses a hall call button (up or down) on the requested floor.
     *
     * @param matcher Match of {@link #CALL_BUTTON_PATTERN}; group 1 is direction,
     *                group 2 is floor number
     */
    private static void handleCallButtonCommand(Matcher matcher) {
        try {
            String callDirection = matcher.group(1);
            String floorNumber = matcher.group(2);

            FloorNumber targetFloor = getFloorNumber(Integer.parseInt(floorNumber));

            if (targetFloor == null) {
                addMessage("Error: Floor " + floorNumber + " does not exist.");
                return;
            }

            DirectionIndicator direction = "u".equals(callDirection)
                    ? DirectionIndicator.UP
                    : DirectionIndicator.DOWN;
            controller.handleHallCall(targetFloor, direction);

            String directionLabel = direction == DirectionIndicator.UP ? "UP" : "DOWN";
            addMessage("✅ Pressed " + directionLabel + " button on floor " + floorNumber);

        } catch (NumberFormatException e) {
            addMessage("Error: Invalid elevator or floor number format.");
        } catch (IllegalArgumentException e) {
            addMessage("Error: " + e.getMessage());
        }
    }

    /**
     * Presses a floor button inside an elevator car.
     *
     * @param matcher Match of {@link #ELEVATOR_BUTTON_PATTERN}; group 1 is
     *                elevator id, group 2 is floor number
     */
    private static void handleElevatorButtonCommand(Matcher matcher) {

        try {
            int elevatorId = Integer.parseInt(matcher.group(1));
            int floorNumber = Integer.parseInt(matcher.group(2));

            Elevator elevator = getElevator(elevatorId);

            if (elevator == null) {
                addMessage("Error: Elevator " + elevatorId + " does not exist.");
                return;
            }

            FloorNumber targetFloor = getFloorNumber(floorNumber);

            if (targetFloor == null) {
                addMessage("Error: Floor " + floorNumber + " does not exist.");
                return;
            }

            controller.pressCabinButton(elevatorId, targetFloor);
            addMessage("✅ Pressed floor " + floorNumber + " button in elevator " + elevatorId);
        } catch (NumberFormatException e) {
            addMessage("Error: Invalid elevator or floor number format.");
        }
    }

    /**
     * Places a randomly named person on a start floor with a destination.
     *
     * @param matcher Match of {@link #PERSON_PATTERN}; group 1 is start floor,
     *                group 2 is destination floor
     */
    private static void handlePersonCommand(Matcher matcher) {
        try {
            FloorNumber start = new FloorNumber(matcher.group(1));
            FloorNumber destination = new FloorNumber(matcher.group(2));
            String name = nameSource.nextName();

            building.addPerson(start, destination, name);
            addMessage("✅ " + name + " waiting on floor " + start.value()
                    + " → " + destination.value());
        } catch (IllegalArgumentException e) {
            addMessage("Error: " + e.getMessage());
        }
    }

    /**
     * Finds a floor number in the building by its numeric value.
     *
     * @param floorNumber Numeric floor label (e.g. 2 for {@code "2"})
     * @return The matching {@link FloorNumber}, or {@code null} if none exists
     */
    private static FloorNumber getFloorNumber(int floorNumber) {
        return building.getFloors().stream()
                .map(Floor::getFloorNumber)
                .filter(fn -> fn.value().equals(String.valueOf(floorNumber)))
                .findFirst()
                .orElse(null);
    }

    /**
     * Finds an elevator by id.
     *
     * @param elevatorId Elevator identifier
     * @return The matching elevator, or {@code null} if none exists
     */
    private static Elevator getElevator(int elevatorId) {
        return building.getElevators().stream()
                .filter(e -> e.getId() == elevatorId)
                .findFirst()
                .orElse(null);
    }

    /**
     * Moves the cursor to the prompt line and clears to the end of that line.
     */
    private static void initTerminal() {
        terminal.puts(InfoCmp.Capability.cursor_address, 0, 0);
        terminal.puts(InfoCmp.Capability.clr_eol);
        terminal.flush();
    }

    /**
     * Redraws examples, recent messages, and building status below the prompt.
     * Arrival notices collected since the last redraw are appended to the
     * message log first, so a rider who just stepped off appears in this pass.
     */
    private static void loadStatusSection() {
        positionTerminalForOutput();

        showExamples();

        for (String notice : controller.drainNotices()) {
            addMessage(notice);
        }

        showLastMessages();

        building.displayState(terminal);

        // Restore cursor back to prompt
        terminal.puts(InfoCmp.Capability.restore_cursor);
        terminal.flush();
    }

    /**
     * Appends a timestamped message to the rolling message list (capped at
     * {@link #MAX_MESSAGES}).
     *
     * @param message Human-readable status or error text
     */
    private static void addMessage(String message) {
        String timestamp = new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
        message = "[" + timestamp + "] " + message;
        if (lastMessages.size() == MAX_MESSAGES) {
            lastMessages.removeFirst();
        }
        lastMessages.add(message);
    }

    /**
     * Prints the recent message log to the terminal.
     */
    private static void showLastMessages() {
        terminal.writer().println("Last messages:");
        for (String message : lastMessages) {
            terminal.writer().println(message);
        }
    }

    /**
     * Prints short examples of supported commands.
     */
    private static void showExamples() {
        terminal.writer().println("Example commands:");
        terminal.writer().println("e2f5  - Press floor 5 button in elevator 2");
        terminal.writer().println("u2    - Press call button Up on floor 2");
        terminal.writer().println("d4    - Press call button Down on floor 4");
        terminal.writer().println("p2d7  - Place a person on floor 2 going to floor 7");
        terminal.writer().println("Q     - Quit");
    }

    /**
     * Saves the prompt cursor position and moves below it, clearing the status
     * area so it can be redrawn.
     */
    private static void positionTerminalForOutput() {
        // Save cursor position (where prompt is)
        terminal.puts(InfoCmp.Capability.save_cursor);

        // Print status starting from line 2 (below prompt)
        terminal.puts(InfoCmp.Capability.cursor_address, 1, 0);
        terminal.puts(InfoCmp.Capability.clr_eos); // clear below prompt
    }
}
