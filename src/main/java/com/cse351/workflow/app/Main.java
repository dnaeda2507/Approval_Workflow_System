package com.cse351.workflow.app;

import com.cse351.workflow.gui.MainWindow;

import java.awt.GraphicsEnvironment;
import java.util.List;

/**
 * Entry point.
 *   (no argument) -> graphical interface (Swing)
 *   --cli         -> interactive console menu
 *   --demo        -> runs the demo scenario in the console
 *   --color / --no-color -> force console colors on / off
 */
public class Main {

    public static void main(String[] args) {
        List<String> options = List.of(args);
        if (options.contains("--color")) {
            Ansi.setEnabled(true);
        }
        if (options.contains("--no-color")) {
            Ansi.setEnabled(false);
        }
        String mode = options.stream()
                .filter(a -> a.equals("--cli") || a.equals("--demo") || a.equals("--gui"))
                .findFirst()
                .orElse("--gui");
        List<String> unknown = options.stream()
                .filter(a -> !List.of("--cli", "--demo", "--gui", "--color", "--no-color").contains(a))
                .toList();
        if (!unknown.isEmpty()) {
            System.out.println("Unknown option(s): " + unknown);
            System.out.println("Usage: java -jar approval-workflow.jar [--gui | --cli | --demo] [--color | --no-color]");
            return;
        }

        switch (mode) {
            case "--cli" -> new ConsoleMenu().run();
            case "--demo" -> new ConsoleMenu().runDemo();
            default -> {
                if (GraphicsEnvironment.isHeadless()) {
                    System.out.println("No display available, starting the console menu instead.");
                    new ConsoleMenu().run();
                } else {
                    MainWindow.launch();
                }
            }
        }
    }
}
