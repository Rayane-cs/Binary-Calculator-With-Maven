package io.github.rayanecs.binarycalculator.ui.viewmodel;

import io.github.rayanecs.binarycalculator.core.alu.Mode;
import java.util.Objects;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/** Holds theme, mode, sound, and playback-speed preferences. */
public final class SettingsViewModel {
    private final CalculatorViewModel calculator;
    private final PlaybackViewModel playback;
    private final ReadOnlyObjectWrapper<Theme> themeState = new ReadOnlyObjectWrapper<>(Theme.LIGHT);
    private final ReadOnlyBooleanWrapper soundEnabledState = new ReadOnlyBooleanWrapper(true);
    private Theme theme = Theme.LIGHT;
    private boolean soundEnabled = true;

    /** Creates settings backed by the calculator and playback models. */
    public SettingsViewModel(CalculatorViewModel calculator, PlaybackViewModel playback) {
        this.calculator = Objects.requireNonNull(calculator, "calculator");
        this.playback = Objects.requireNonNull(playback, "playback");
    }

    /** Available application themes. */
    public enum Theme {
        /** A light interface palette. */
        LIGHT,
        /** A dark interface palette. */
        DARK
    }

    /** Returns the selected theme. */
    public Theme theme() {
        return theme;
    }

    /** Returns the selected theme as an observable value. */
    public ReadOnlyObjectProperty<Theme> themeProperty() {
        return themeState.getReadOnlyProperty();
    }

    /** Sets the selected theme. */
    public void setTheme(Theme theme) {
        this.theme = Objects.requireNonNull(theme, "theme");
        themeState.set(theme);
    }

    /** Switches between light and dark themes. */
    public void toggleTheme() {
        setTheme(theme == Theme.LIGHT ? Theme.DARK : Theme.LIGHT);
    }

    /** Returns whether sound effects are enabled. */
    public boolean soundEnabled() {
        return soundEnabled;
    }

    /** Returns whether sound effects are enabled as an observable value. */
    public ReadOnlyBooleanProperty soundEnabledProperty() {
        return soundEnabledState.getReadOnlyProperty();
    }

    /** Enables or disables sound effects. */
    public void setSoundEnabled(boolean enabled) {
        soundEnabled = enabled;
        soundEnabledState.set(enabled);
    }

    /** Switches sound effects on or off. */
    public void toggleSound() {
        setSoundEnabled(!soundEnabled);
    }

    /** Returns the number interpretation selected in the calculator. */
    public Mode mode() {
        return calculator.mode();
    }

    /** Sets the calculator number interpretation. */
    public void setMode(Mode mode) {
        calculator.setMode(mode);
    }

    /** Switches the calculator between signed and unsigned interpretation. */
    public void toggleMode() {
        calculator.toggleMode();
    }

    /** Returns the playback animation speed. */
    public double animationSpeed() {
        return playback.speed();
    }

    /** Sets the playback animation speed. */
    public void setAnimationSpeed(double speed) {
        playback.setSpeed(speed);
    }
}
