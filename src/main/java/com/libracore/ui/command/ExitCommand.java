package com.libracore.ui.command;

import com.libracore.ui.console.ConsolePrinter;

/**
 * Command implementation that terminates the application process.
 */
public final class ExitCommand implements Command {

    @Override
    public void execute() {
        ConsolePrinter.printDoubleLine();
        System.out.println("  Thank you for using LibraCore Enterprise. Goodbye!");
        ConsolePrinter.printDoubleLine();
        System.exit(0);
    }
}
