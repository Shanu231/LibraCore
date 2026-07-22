package com.libracore.ui.menu;

import com.libracore.ui.command.CommandInvoker;
import com.libracore.ui.console.ConsolePrinter;
import com.libracore.ui.console.InputReader;
import com.libracore.ui.util.ConsoleColors;

import java.util.List;

/**
 * Standard renderer for console menus.
 */
public final class MenuRenderer {

    private static final CommandInvoker invoker = new CommandInvoker();

    private MenuRenderer() {
        // Prevent instantiation
    }

    /**
     * Renders a list of menu options inside standard borders, captures choice inputs,
     * and triggers execution workflows.
     *
     * @param title the title of the menu.
     * @param options the list of options to display.
     */
    public static void renderMenu(String title, List<MenuOption> options) {
        if (options == null || options.isEmpty()) {
            return;
        }

        ConsolePrinter.printHeader(title);

        for (int i = 0; i < options.size(); i++) {
            System.out.printf(ConsoleColors.CYAN + "  [" + ConsoleColors.WHITE + "%d" + ConsoleColors.CYAN + "] " 
                    + ConsoleColors.RESET + "%s%n", i + 1, options.get(i).getLabel());
        }

        ConsolePrinter.printSingleLine();
        
        int choice = InputReader.readInt("Select an option: ", 1, options.size());
        
        // Execute the command associated with the chosen option
        MenuOption selectedOption = options.get(choice - 1);
        invoker.invoke(selectedOption.getCommand());
    }
}
