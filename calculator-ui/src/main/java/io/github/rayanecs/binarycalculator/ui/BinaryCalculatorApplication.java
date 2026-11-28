package io.github.rayanecs.binarycalculator.ui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;

/** Starts the empty, resizable JavaFX window for the binary calculator. */
public class BinaryCalculatorApplication extends Application {
    @Override
    public void start(Stage stage) {
        stage.setTitle(WindowDefaults.WINDOW_TITLE);
        stage.setScene(new Scene(new Pane(), WindowDefaults.INITIAL_WIDTH, WindowDefaults.INITIAL_HEIGHT));
        stage.setResizable(WindowDefaults.WINDOW_RESIZABLE);
        stage.show();
    }
}
