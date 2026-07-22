package com.libracore.ui.console;

import com.libracore.ui.util.ConsoleColors;

/**
 * Renders high-quality ASCII art logos and headers.
 */
public final class BannerPrinter {

    private BannerPrinter() {
        // Prevent instantiation
    }

    /**
     * Prints the primary application ASCII banner logo.
     */
    public static void printWelcomeBanner() {
        System.out.println(ConsoleColors.CYAN + ConsoleColors.BOLD);
        System.out.println("  ██╗      ██████╗██████╗  █████╗  ██████╗ ██████╗ ██████╗ ███████╗");
        System.out.println("  ██║      ██╔═══╝██╔══██╗██╔══██╗██╔════╝██╔═══██╗██╔══██╗██╔════╝");
        System.out.println("  ██║      █████╗  ██████╔╝███████║██║     ██║   ██║██████╔╝█████╗  ");
        System.out.println("  ██║      ██╔══╝  ██╔══██╗██╔══██║██║     ██║   ██║██╔══██╗██╔══╝  ");
        System.out.println("  ███████╗███████╗██████╔╝██║  ██║╚██████╗╚██████╔╝██║  ██║███████╗");
        System.out.println("  ╚══════╝╚══════╝╚═════╝ ╚═╝  ╚═╝ ╚═════╝ ╚═════╝ ╚═╝  ╚═╝╚══════╝");
        System.out.println("                     ENTERPRISE LIBRARY SYSTEM");
        System.out.println("  Version: 1.0.0 | Active Database: MySQL 8 | Java 25");
        System.out.println(ConsoleColors.RESET);
    }
}
