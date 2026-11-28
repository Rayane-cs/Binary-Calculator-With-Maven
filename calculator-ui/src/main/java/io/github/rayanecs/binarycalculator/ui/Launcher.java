package io.github.rayanecs.binarycalculator.ui;

import javafx.application.Application;

/** Provides the plain Java entry point used to launch the JavaFX application. */
public final class Launcher {
    private Launcher() {
    }

    /** Launches the JavaFX application. */
    public static void main(String[] args) {
        Application.launch(BinaryCalculatorApplication.class, args);
    }
}
