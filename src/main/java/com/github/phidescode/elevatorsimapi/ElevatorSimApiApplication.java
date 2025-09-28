package com.github.phidescode.elevatorsimapi;

import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ElevatorSimApiApplication {

    private static Building building;
    private static Scanner scanner;
    private static final Pattern ELEVATOR_BUTTON_PATTERN = Pattern.compile("^e(\\d+)f(\\d+)$");

    public static void main(String[] args) {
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

            // Display initial building state
            displayBuildingState();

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
        }
    }

    private static void runSimulation() {
        boolean running = true;

        while (running) {
            System.out.print("\n> ");
            String input = scanner.nextLine().trim().toLowerCase();

            switch (input) {
                case "q", "quit", "exit" -> {
                    System.out.println("Shutting down simulation...");
                    running = false;
                }
                case "s", "status" ->
                    displayBuildingState();
                case "h", "help" ->
                    showHelp();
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

                    displayBuildingState();
                }
            }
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
        clearTerminal();
        building.displayState();
    }

    private static void clearTerminal() {
        // Clear screen using ANSI escape sequences
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }
}
