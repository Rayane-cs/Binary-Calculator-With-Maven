package io.github.rayanecs.binarycalculator.ui.viewmodel;

import io.github.rayanecs.binarycalculator.core.alu.Mode;
import java.util.Objects;

/** Holds theme, mode, sound, and playback-speed preferences. */
public final class SettingsViewModel {
    private final CalculatorViewModel calculator;
    private final PlaybackViewModel playback;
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

    /** Sets the selected theme. */
    public void setTheme(Theme theme) {
        this.theme = Objects.requireNonNull(theme, "theme");
    }

    /** Switches between light and dark themes. */
    public void toggleTheme() {
        setTheme(theme == Theme.LIGHT ? Theme.DARK : Theme.LIGHT);
    }

    /** Returns whether sound effects are enabled. */
    public boolean soundEnabled() {
        return soundEnabled;
    }

    /** Enables or disables sound effects. */
    public void setSoundEnabled(boolean enabled) {
        soundEnabled = enabled;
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
