package com.libracore.ui.command;

import com.libracore.exception.LibraCoreException;
import com.libracore.ui.console.ConsolePrinter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Invokes command execution blocks, captures and logs unhandled exceptions,
 * and reports user-friendly warnings.
 */
public final class CommandInvoker {

    private static final Logger logger = LogManager.getLogger(CommandInvoker.class);

    /**
     * Executes a command safely, catching and wrapping runtime errors.
     *
     * @param command the Command to execute.
     */
    public void invoke(Command command) {
        if (command == null) {
            return;
        }
        try {
            logger.debug("Invoking execution block for command: {}", command.getClass().getSimpleName());
            command.execute();
        } catch (LibraCoreException e) {
            logger.warn("Known domain exception encountered during command invocation", e);
            ConsolePrinter.printError(e.getMessage());
        } catch (Exception e) {
            logger.error("Unexpected runtime exception during command execution", e);
            ConsolePrinter.printError("An unexpected system error occurred. Please contact the administrator.");
        }
    }
}
