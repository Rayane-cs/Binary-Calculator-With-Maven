package io.github.rayanecs.binarycalculator.ui.viewmodel;

import io.github.rayanecs.binarycalculator.core.trace.Trace;
import java.util.Objects;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/** Coordinates calculator execution, circuit playback, and the active screen. */
public final class CalculatorSessionViewModel {
    private final CalculatorViewModel calculator;
    private final PlaybackViewModel playback;
    private final ReadOnlyObjectWrapper<Screen> screenState = new ReadOnlyObjectWrapper<>(Screen.CALCULATOR);

    /** Creates a session backed by the calculator and playback models. */
    public CalculatorSessionViewModel(CalculatorViewModel calculator, PlaybackViewModel playback) {
        this.calculator = Objects.requireNonNull(calculator, "calculator");
        this.playback = Objects.requireNonNull(playback, "playback");
    }

    /** The screens available in a calculator session. */
    public enum Screen {
        /** The editable calculator display. */
        CALCULATOR,
        /** The trace driven circuit display. */
        CIRCUIT
    }

    /** Returns the currently active screen. */
    public Screen screen() {
        return screenState.get();
    }

    /** Returns the currently active screen as an observable value. */
    public ReadOnlyObjectProperty<Screen> screenProperty() {
        return screenState.getReadOnlyProperty();
    }

    /** Computes the selected operation and starts playback when a trace is available. */
    public void compute() {
        screenState.set(Screen.CALCULATOR);
        playback.clear();
        calculator.compute();
        calculator.trace().ifPresent(this::showCircuit);
    }

    /** Routes calculator and circuit keyboard shortcuts to their view-model actions. */
    public void handleKey(String key) {
        Objects.requireNonNull(key, "key");
        if ("Enter".equals(key) && screen() == Screen.CALCULATOR) {
            compute();
        } else if ("Escape".equals(key) && screen() == Screen.CIRCUIT) {
            backToCalculator();
        } else if (screen() == Screen.CALCULATOR) {
            calculator.pressKey(key);
        }
    }

    /** Stops playback and returns to the editable calculator. */
    public void backToCalculator() {
        playback.pause();
        screenState.set(Screen.CALCULATOR);
    }

    private void showCircuit(Trace trace) {
        playback.load(trace);
        screenState.set(Screen.CIRCUIT);
        playback.play();
    }
}
