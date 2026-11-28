package io.github.rayanecs.binarycalculator.ui.view;

import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorSessionViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.PlaybackViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.SettingsViewModel;
import java.util.Objects;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;

/** Displays the calculator or its trace driven circuit screen. */
public final class CalculatorShellView extends StackPane {
    private final CalculatorView calculatorView;
    private final CircuitView circuitView;
    private final CalculatorSessionViewModel session;

    /** Creates both screens and switches them when the session changes screens. */
    public CalculatorShellView(
            CalculatorViewModel calculator,
            PlaybackViewModel playback,
            SettingsViewModel settings,
            CalculatorSessionViewModel session) {
        this.session = Objects.requireNonNull(session, "session");
        calculatorView = new CalculatorView(calculator, settings, session::compute);
        circuitView = new CircuitView(calculator, playback, settings, session);
        session.screenProperty().addListener((observable, previous, current) -> show(current));
        show(session.screen());
    }

    /** Applies the stylesheet for the currently visible screen. */
    public void applyTheme(Scene scene) {
        if (session.screen() == CalculatorSessionViewModel.Screen.CIRCUIT) {
            circuitView.applyTheme(scene);
        } else {
            calculatorView.applyTheme(scene);
        }
    }

    private void show(CalculatorSessionViewModel.Screen screen) {
        getChildren().setAll(screen == CalculatorSessionViewModel.Screen.CIRCUIT ? circuitView : calculatorView);
        if (getScene() != null) {
            applyTheme(getScene());
        }
    }
}
