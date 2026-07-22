package com.libracore.ui.menu;

import com.libracore.ui.command.Command;
import java.util.Objects;

/**
 * Binds a menu text label to its execution Command logic.
 */
public final class MenuOption {

    private final String label;
    private final Command command;

    /**
     * Constructs a MenuOption.
     *
     * @param label row text description.
     * @param command associated command.
     */
    public MenuOption(String label, Command command) {
        this.label = Objects.requireNonNull(label, "Menu option label must not be null.");
        this.command = Objects.requireNonNull(command, "Menu option command must not be null.");
    }

    public String getLabel() {
        return label;
    }

    public Command getCommand() {
        return command;
    }

    @Override
    public String toString() {
        return label;
    }
}
