package com.libracore.ui.command;

/**
 * Standard behavioral contract of the Command design pattern.
 * Decouples menu trigger inputs from business executions.
 */
@FunctionalInterface
public interface Command {

    /**
     * Executes the business behavior wrapped by this Command.
     */
    void execute();
}
