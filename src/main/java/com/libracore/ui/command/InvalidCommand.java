package com.libracore.ui.command;

import com.libracore.ui.console.ConsolePrinter;

/**
 * Command fallback implementation for invalid selections.
 */
public final class InvalidCommand implements Command {

    @Override
    public void execute() {
        ConsolePrinter.printError("Invalid choice. Please select an option from the menu.");
    }
}
