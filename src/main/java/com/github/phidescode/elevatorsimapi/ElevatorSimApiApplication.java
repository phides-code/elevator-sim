package com.github.phidescode.elevatorsimapi;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ElevatorSimApiApplication {

    private static Building building;
    private static Scanner scanner;
    private static ScheduledExecutorService scheduler;
    private static final Pattern ELEVATOR_BUTTON_PATTERN = Pattern.compile("^e(\\d+)f(\\d+)$");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    public static void zmain(String[] args) {
        System.out.println("=== Elevator Simulation ===");

        if (args.length < 2) {
            System.out.println("Usage: java ElevatorSimApiApplication <number_of_floors> <number_of_elevators>");
            System.out.println("Example: java ElevatorSimApiApplication 10 3");
            return;
        }

        try {
            int floors = Integer.parseInt(args[0]);
            int elevators = Integer.parseInt(args[1]);

            System.out.println("Starting simulation:");
            System.out.println("Floors: " + floors);
            System.out.println("Elevators: " + elevators);
            System.out.println();

            // Create the building
            building = new Building(floors, elevators);
            scanner = new Scanner(System.in);

            // Start the auto-update scheduler
            startAutoUpdate();

            // Display initial status
            displayLiveStatus();

            System.out.println("\nBuilding created successfully! Simulation ready to start.");
            System.out.println("Type 'q' to quit, 's' to show status, or 'help' for commands.");

            // Start the simulation loop
            runSimulation();

        } catch (NumberFormatException e) {
            System.out.println("Error: Invalid number format. Please provide valid integers.");
            System.out.println("Example: java ElevatorSimApiApplication 10 3");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        } finally {
            if (scanner != null) {
                scanner.close();
            }
            if (scheduler != null) {
                scheduler.shutdown();
            }
        }
    }

    private static void startAutoUpdate() {
        scheduler = Executors.newScheduledThreadPool(2);

        // Auto-update display every second WITHOUT clearing terminal
        scheduler.scheduleAtFixedRate(() -> {
            displayStatusOnly(); // Don't clear terminal during auto-update
        }, 1, 1, TimeUnit.SECONDS);

        // Input listener thread
        // Input listener thread
        scheduler.submit(() -> {
            while (true) {
                try {
                    System.out.print("\033[999;1H> "); // Position cursor at bottom
                    String input = scanner.nextLine().trim();
                    processInput(input);
                } catch (Exception e) {
                    break;
                }
            }
        });
    }

    private static void displayLiveStatus() {
        clearTerminal(); // Only clear when user explicitly requests status
        displayBuildingState();
        displayCurrentTime();
        System.out.print("\n> ");
    }

    private static void displayStatusOnly() {
        // Move cursor to top without clearing screen
        System.out.print("\033[H");
        displayBuildingState();
        displayCurrentTime();
        // Move cursor to bottom for prompt, don't print it here
        System.out.print("\033[999;1H"); // Move to bottom of screen
    }

    private static void processInput(String input) {
        switch (input.toLowerCase()) {
            case "q", "quit", "exit" -> {
                System.out.println("Shutting down simulation...");
                System.exit(0);
            }
            case "s", "status" -> {
                displayLiveStatus();
            }
            case "h", "help" -> {
                showHelp();
            }
            case "" -> {
                // Empty input, do nothing
            }
            default -> {
                // Check if it's an elevator button command
                if (handleElevatorButtonCommand(input)) {
                    // Command was handled successfully
                } else {
                    System.out.println("Unknown command: '" + input + "'. Type 'help' for available commands.");
                }
            }
        }
    }

    private static void runSimulation() {
        // This method is now just a placeholder since input is handled in the thread
        // The main thread just waits to keep the program running
        try {
            Thread.currentThread().join(); // Wait indefinitely instead of sleeping in loop
        } catch (InterruptedException e) {
            // Program is shutting down
        }
    }

    private static boolean handleElevatorButtonCommand(String input) {
        Matcher matcher = ELEVATOR_BUTTON_PATTERN.matcher(input.toLowerCase());
        if (matcher.matches()) {
            try {
                int elevatorId = Integer.parseInt(matcher.group(1));
                int floorNumber = Integer.parseInt(matcher.group(2));

                // Find the elevator
                Elevator elevator = building.getElevators().stream()
                        .filter(e -> e.getId() == elevatorId)
                        .findFirst()
                        .orElse(null);

                if (elevator == null) {
                    System.out.println("Error: Elevator " + elevatorId + " does not exist.");
                    return true;
                }

                // Find the floor number
                FloorNumber targetFloor = building.getFloors().stream()
                        .map(Floor::getFloorNumber)
                        .filter(fn -> fn.value().equals(String.valueOf(floorNumber)))
                        .findFirst()
                        .orElse(null);

                if (targetFloor == null) {
                    System.out.println("Error: Floor " + floorNumber + " does not exist.");
                    return true;
                }

                // Press the button
                elevator.getButtonPanel().pressButton(targetFloor);
                System.out.println("✅ Pressed floor " + floorNumber + " button in elevator " + elevatorId);
                return true;

            } catch (NumberFormatException e) {
                System.out.println("Error: Invalid elevator or floor number format.");
                return true;
            }
        }
        return false;
    }

    private static void showHelp() {
        System.out.println("\n=== Available Commands ===");
        System.out.println("q, quit, exit  - Quit the simulation");
        System.out.println("s, status      - Show current building status");
        System.out.println("h, help        - Show this help message");
        System.out.println("e<id>f<floor>  - Press floor button in elevator (e.g., e1f3)");
        System.out.println("\nExamples:");
        System.out.println("  e1f3  - Press floor 3 button in elevator 1");
        System.out.println("  e2f5  - Press floor 5 button in elevator 2");
    }

    private static void displayBuildingState() {
//        building.displayState();
    }

    private static void displayCurrentTime() {
        LocalDateTime now = LocalDateTime.now();
        String timeString = now.format(TIME_FORMATTER);
        System.out.println("\n" + "=".repeat(60));
        System.out.println("🕐 Current Time: " + timeString);
        System.out.println("=".repeat(60));
    }

    private static void clearTerminal() {
        // Clear screen using ANSI escape sequences
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }
}
