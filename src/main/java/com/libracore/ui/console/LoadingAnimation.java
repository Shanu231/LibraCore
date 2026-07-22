package com.libracore.ui.console;

import com.libracore.ui.util.ConsoleColors;

/**
 * Handles terminal spinner animations for asynchronous feedback simulation.
 */
public final class LoadingAnimation {

    private LoadingAnimation() {
        // Prevent instantiation
    }

    /**
     * Renders a console spinner animation.
     *
     * @param message text description printed alongside the spinner.
     * @param durationMs total run duration in milliseconds.
     */
    public static void showSpinner(String message, int durationMs) {
        System.out.print(ConsoleColors.WHITE + message + " " + ConsoleColors.RESET);
        char[] spinners = {'|', '/', '-', '\\'};
        long end = System.currentTimeMillis() + durationMs;
        int i = 0;
        try {
            while (System.currentTimeMillis() < end) {
                System.out.print(ConsoleColors.CYAN + "\r" + message + " " + spinners[i % 4] + ConsoleColors.RESET);
                i++;
                Thread.sleep(150);
            }
            // Clear spinner char
            System.out.print("\r" + message + " Done.\n");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
