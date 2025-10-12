package com.github.phidescode.elevatorsimapi;

import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;
import java.util.regex.Pattern;

import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.InfoCmp;

public class SimulationMain {

    public static final int MILLIS = 500;
    public static final String INVALID_ARGUMENTS = "Usage: java SimulationMain <number_of_floors> <number_of_elevators>";
    public static final String EXAMPLE_USAGE = "Example: java SimulationMain 10 3";
    public static final String INVALID_NUMBER_FORMAT = "Error: Invalid number format. Please provide valid integers.";
    private static volatile boolean running = true;
    private static volatile String lastCommand = "";

    private static Building building;
    private static Scanner scanner;
    private static final Pattern ELEVATOR_BUTTON_PATTERN = Pattern.compile("^e(\\d+)f(\\d+)$");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    Terminal terminal;

    public static void main(String[] args) throws Exception {

        Terminal terminal = TerminalBuilder.terminal();
        String errorMessage = "";

        if (args.length < 2) {
            errorMessage = INVALID_ARGUMENTS + "\n" + EXAMPLE_USAGE;
            wrapUp(terminal, errorMessage);
            return;
        }

        try {
            int floors = Integer.parseInt(args[0]);
            int elevators = Integer.parseInt(args[1]);

            building = new Building(floors, elevators);

            // Clear the screen and move cursor to top-left
            initTerminal(terminal);

            // Thread: periodically refresh status below prompt
            startStatusThread(terminal);

            mainLoop(terminal);
        } catch (NumberFormatException e) {
            errorMessage = INVALID_NUMBER_FORMAT + "\n" + EXAMPLE_USAGE;
        } catch (IllegalArgumentException e) {
            errorMessage = "Error: " + e.getMessage();
        } finally {
            wrapUp(terminal, errorMessage);
        }
    }

    private static void wrapUp(Terminal terminal, String errorMessage) throws IOException {
        terminal.puts(InfoCmp.Capability.clear_screen);
        terminal.writer().println(errorMessage + "\nExiting...");
        terminal.flush();
        terminal.close();
    }

    private static void startStatusThread(Terminal terminal) {
        Thread statusThread = new Thread(() -> {
            while (running) {
                printStatusBelowPrompt(terminal);
                try {
                    Thread.sleep(MILLIS);
                } catch (InterruptedException ignored) {
                }
            }
        });
        statusThread.setDaemon(true);
        statusThread.start();
    }

    private static void mainLoop(Terminal terminal) {
        LineReader reader = LineReaderBuilder.builder()
                .terminal(terminal)
                .option(LineReader.Option.CASE_INSENSITIVE, true)
                .build();

        // Input loop: keep prompt fixed on first line
        while (running) {
            try {
                // Move cursor to prompt line, clear to end, and reprint it
                initTerminal(terminal);

                String line = reader.readLine();
                if (line == null || line.trim().equalsIgnoreCase("quit") || line.trim().equalsIgnoreCase("q")) {
                    running = false;
                    break;
                }

                lastCommand = line;
            } catch (UserInterruptException e) {
                // This happens when user presses Ctrl-C
                running = false;
                break;
            }
        }
    }

    private static void initTerminal(Terminal terminal) {
        terminal.puts(InfoCmp.Capability.cursor_address, 0, 0);
        terminal.puts(InfoCmp.Capability.clr_eol);
        terminal.flush();
    }

    private static void printStatusBelowPrompt(Terminal terminal) {
        // Save cursor position (where prompt is)
        terminal.puts(InfoCmp.Capability.save_cursor);

        // Print status starting from line 2 (below prompt)
        terminal.puts(InfoCmp.Capability.cursor_address, 1, 0);
        terminal.puts(InfoCmp.Capability.clr_eos); // clear below prompt

        building.displayState(terminal);

        // Restore cursor back to prompt
        terminal.puts(InfoCmp.Capability.restore_cursor);
        terminal.flush();
    }
}
