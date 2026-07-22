package com.libracore.ui;

/**
 * Standard public main entry point for the LibraCore Enterprise application.
 */
public class MainApp {

    /**
     * Bootstraps the application.
     *
     * @param args command line arguments.
     */
    public static void main(String[] args) {
        // Instantiate and start UI workflow
        new ApplicationUI().start();
    }
}
