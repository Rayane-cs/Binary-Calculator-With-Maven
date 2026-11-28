package io.github.rayanecs.binarycalculator.ui.viewmodel;

import io.github.rayanecs.binarycalculator.core.trace.Trace;
import io.github.rayanecs.binarycalculator.core.trace.TraceTick;
import java.util.Objects;
import java.util.Optional;

/** Tracks trace playback state without depending on JavaFX controls or timers. */
public final class PlaybackViewModel {
    private Trace trace;
    private int currentTick;
    private boolean playing;
    private double speed = 1.0;

    /** Loads a trace and positions playback at tick zero. */
    public void load(Trace trace) {
        this.trace = Objects.requireNonNull(trace, "trace");
        currentTick = 0;
        playing = false;
    }

    /** Returns the loaded trace, if any. */
    public Optional<Trace> trace() {
        return Optional.ofNullable(trace);
    }

    /** Returns the current trace tick. */
    public int currentTick() {
        return currentTick;
    }

    /** Returns whether playback is active. */
    public boolean isPlaying() {
        return playing;
    }

    /** Returns playback speed, where {@code 1.0} is normal speed. */
    public double speed() {
        return speed;
    }

    /** Starts playback when a later trace tick is available. */
    public void play() {
        if (trace != null && !trace.ticks().isEmpty() && currentTick < lastTick()) {
            playing = true;
        }
    }

    /** Pauses playback. */
    public void pause() {
        playing = false;
    }

    /** Advances to the next available trace tick and pauses playback. */
    public void stepForward() {
        pause();
        if (trace == null) {
            return;
        }
        for (TraceTick tick : trace.ticks()) {
            if (tick.tick() > currentTick) {
                currentTick = tick.tick();
                return;
            }
        }
    }

    /** Moves to the previous available trace tick and pauses playback. */
    public void stepBack() {
        pause();
        if (trace == null) {
            return;
        }
        int previousTick = 0;
        for (TraceTick tick : trace.ticks()) {
            if (tick.tick() >= currentTick) {
                break;
            }
            previousTick = tick.tick();
        }
        currentTick = previousTick;
    }

    /** Rewinds playback to tick zero and stops it. */
    public void restart() {
        currentTick = 0;
        pause();
    }

    /** Changes playback speed to a finite positive multiplier. */
    public void setSpeed(double speed) {
        if (!Double.isFinite(speed) || speed <= 0.0) {
            throw new IllegalArgumentException("Playback speed must be finite and greater than zero.");
        }
        this.speed = speed;
    }

    private int lastTick() {
        return trace.ticks().get(trace.ticks().size() - 1).tick();
    }
}
