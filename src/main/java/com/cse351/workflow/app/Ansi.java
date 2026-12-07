package com.cse351.workflow.app;

/**
 * Colors for the console (ANSI escape codes). Turned on automatically only where they are known
 * to work (a real terminal, and on Windows only inside Windows Terminal), so old consoles do not
 * show raw codes. "--color" forces them on, "--no-color" (or the NO_COLOR variable) off.
 */
public final class Ansi {

    private static boolean enabled = detect();

    private Ansi() { }

    private static boolean detect() {
        if (System.console() == null || System.getenv("NO_COLOR") != null) {
            return false;
        }
        boolean windows = System.getProperty("os.name", "").startsWith("Windows");
        return !windows || System.getenv("WT_SESSION") != null || System.getenv("TERM") != null;
    }

    public static void setEnabled(boolean on) { enabled = on; }

    public static boolean isEnabled() { return enabled; }

    public static String red(String s) { return wrap("31", s); }
    public static String green(String s) { return wrap("32", s); }
    public static String yellow(String s) { return wrap("33", s); }
    public static String blue(String s) { return wrap("34", s); }
    public static String gray(String s) { return wrap("90", s); }
    public static String bold(String s) { return wrap("1", s); }

    private static String wrap(String code, String s) {
        return enabled ? "\u001B[" + code + "m" + s + "\u001B[0m" : s;
    }
}
