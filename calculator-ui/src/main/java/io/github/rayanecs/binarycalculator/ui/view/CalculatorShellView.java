package io.github.rayanecs.binarycalculator.ui.view;

import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorSessionViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.PlaybackViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.SettingsViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.SettingsViewModel.Theme;
import java.util.Objects;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/** Displays the calculator or its trace driven circuit screen. */
public final class CalculatorShellView extends StackPane {
    private final CalculatorView calculatorView;
    private final CircuitView circuitView;
    private final CalculatorSessionViewModel session;
    private final SettingsViewModel settings;
    private FadeTransition transition;

    /** Creates both screens and switches them when the session changes screens. */
    public CalculatorShellView(
            CalculatorViewModel calculator,
            PlaybackViewModel playback,
            SettingsViewModel settings,
            CalculatorSessionViewModel session) {
        this.session = Objects.requireNonNull(session, "session");
        this.settings = Objects.requireNonNull(settings, "settings");
        calculatorView = new CalculatorView(calculator, settings, session::compute, this::openSettings);
        circuitView = new CircuitView(calculator, playback, settings, session, this::openSettings);
        session.screenProperty().addListener((observable, previous, current) -> show(current));
        settings.themeProperty().addListener((observable, previous, current) -> {
            if (getScene() != null) {
                applyTheme(getScene());
            }
        });
        sceneProperty().addListener((observable, previous, current) -> {
            if (current != null) {
                Platform.runLater(this::focusCurrentScreen);
            }
        });
        addEventFilter(KeyEvent.KEY_PRESSED, this::handleKeyPressed);
        show(session.screen());
    }

    /** Applies the shared stylesheets and selected theme to the scene. */
    public void applyTheme(Scene scene) {
        scene.getStylesheets().setAll(
                getClass().getResource("calculator.css").toExternalForm(),
                getClass().getResource("circuit.css").toExternalForm(),
                getClass().getResource(settings.theme() == Theme.LIGHT ? "light.css" : "dark.css")
                        .toExternalForm());
    }

    private void show(CalculatorSessionViewModel.Screen screen) {
        Node next = screen == CalculatorSessionViewModel.Screen.CIRCUIT ? circuitView : calculatorView;
        if (getChildren().contains(next)) {
            return;
        }
        if (transition != null) {
            transition.stop();
        }
        boolean animate = getScene() != null && getScene().getWindow() != null;
        next.setOpacity(animate ? 0 : 1);
        getChildren().setAll(next);
        if (animate) {
            transition = new FadeTransition(Duration.millis(180), next);
            transition.setFromValue(0);
            transition.setToValue(1);
            transition.play();
            Platform.runLater(this::focusCurrentScreen);
        }
    }

    private void openSettings() {
        if (getScene() != null) {
            new SettingsPanel(getScene().getWindow(), settings).showAndWait();
        }
    }

    private void handleKeyPressed(KeyEvent event) {
        KeyCode key = event.getCode();
        if (key == KeyCode.ESCAPE && session.screen() == CalculatorSessionViewModel.Screen.CIRCUIT) {
            session.handleKey("Escape");
        } else if (session.screen() == CalculatorSessionViewModel.Screen.CALCULATOR) {
            if (key == KeyCode.ENTER) {
                session.handleKey("Enter");
            } else if (key == KeyCode.DIGIT0 || key == KeyCode.NUMPAD0) {
                session.handleKey("0");
            } else if (key == KeyCode.DIGIT1 || key == KeyCode.NUMPAD1) {
                session.handleKey("1");
            } else {
                return;
            }
        } else {
            return;
        }
        event.consume();
    }

    private void focusCurrentScreen() {
        if (session.screen() == CalculatorSessionViewModel.Screen.CIRCUIT) {
            circuitView.focusReturnButton();
        } else {
            calculatorView.focusFirstInputBit();
        }
    }
}
