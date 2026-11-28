package io.github.rayanecs.binarycalculator.ui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;

/** Starts the empty, resizable JavaFX window for the binary calculator. */
public class BinaryCalculatorApplication extends Application {
    /** The title displayed in the application window. */
    public static final String WINDOW_TITLE = "Binary Calculator";

    /** The initial width of the application window in pixels. */
    public static final double INITIAL_WIDTH = 1280.0;

    /** The initial height of the application window in pixels. */
    public static final double INITIAL_HEIGHT = 800.0;

    /** Whether the application window can be resized. */
    public static final boolean WINDOW_RESIZABLE = true;

    @Override
    public void start(Stage stage) {
        stage.setTitle(WINDOW_TITLE);
        stage.setScene(new Scene(new Pane(), INITIAL_WIDTH, INITIAL_HEIGHT));
        stage.setResizable(WINDOW_RESIZABLE);
        stage.show();
    }
}
