package io.github.rayanecs.binarycalculator.ui.viewmodel;

import io.github.rayanecs.binarycalculator.core.trace.Trace;
import io.github.rayanecs.binarycalculator.core.trace.TraceEvent;
import io.github.rayanecs.binarycalculator.core.trace.NarrationEntry;
import io.github.rayanecs.binarycalculator.core.trace.TraceTick;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/** Tracks trace playback state without depending on JavaFX controls or timers. */
public final class PlaybackViewModel {
    private Trace trace;
    private int currentTick;
    private boolean playing;
    private double speed = 1.0;
    private final ReadOnlyObjectWrapper<Trace> traceState = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyIntegerWrapper currentTickState = new ReadOnlyIntegerWrapper();
    private final ReadOnlyBooleanWrapper playingState = new ReadOnlyBooleanWrapper();
    private final ReadOnlyDoubleWrapper speedState = new ReadOnlyDoubleWrapper(1.0);
    private final ReadOnlyObjectWrapper<NarrationEntry> currentNarrationState = new ReadOnlyObjectWrapper<>();

    /** Loads a trace and positions playback at tick zero. */
    public void load(Trace trace) {
        this.trace = Objects.requireNonNull(trace, "trace");
        traceState.set(trace);
        currentTick = 0;
        currentTickState.set(currentTick);
        playing = false;
        playingState.set(false);
        updateNarration();
    }

    /** Clears the loaded trace and stops playback while preserving its speed. */
    public void clear() {
        trace = null;
        traceState.set(null);
        currentTick = 0;
        currentTickState.set(0);
        setPlaying(false);
        currentNarrationState.set(null);
    }

    /** Returns the loaded trace, if any. */
    public Optional<Trace> trace() {
        return Optional.ofNullable(trace);
    }

    /** Returns the loaded trace as an observable value. */
    public ReadOnlyObjectProperty<Trace> traceProperty() {
        return traceState.getReadOnlyProperty();
    }

    /** Returns the current trace tick. */
    public int currentTick() {
        return currentTick;
    }

    /** Returns the current trace tick as an observable value. */
    public ReadOnlyIntegerProperty currentTickProperty() {
        return currentTickState.getReadOnlyProperty();
    }

    /** Returns whether playback is active. */
    public boolean isPlaying() {
        return playing;
    }

    /** Returns whether playback is active as an observable value. */
    public ReadOnlyBooleanProperty playingProperty() {
        return playingState.getReadOnlyProperty();
    }

    /** Returns playback speed, where {@code 1.0} is normal speed. */
    public double speed() {
        return speed;
    }

    /** Returns playback speed as an observable value. */
    public ReadOnlyDoubleProperty speedProperty() {
        return speedState.getReadOnlyProperty();
    }

    /** Returns the final tick shared by gate events and narration entries. */
    public int finalTick() {
        return lastTick();
    }

    /** Returns the narration entry active at the current tick, if one is available. */
    public Optional<NarrationEntry> currentNarration() {
        return Optional.ofNullable(currentNarrationState.get());
    }

    /** Returns the current narration entry as an observable value. */
    public ReadOnlyObjectProperty<NarrationEntry> currentNarrationProperty() {
        return currentNarrationState.getReadOnlyProperty();
    }

    /** Returns gate events scheduled exactly at the current tick. */
    public List<TraceEvent> eventsAtCurrentTick() {
        if (trace == null) {
            return List.of();
        }
        return trace.ticks().stream()
                .filter(tick -> tick.tick() == currentTick)
                .findFirst()
                .map(TraceTick::events)
                .orElse(List.of());
    }

    /** Returns the latest value of each wire through the current tick. */
    public Map<String, Boolean> wireValuesAtCurrentTick() {
        Map<String, Boolean> values = new LinkedHashMap<>();
        if (trace != null) {
            for (TraceTick tick : trace.ticks()) {
                if (tick.tick() > currentTick) {
                    break;
                }
                for (TraceEvent event : tick.events()) {
                    values.put(event.outputWireId(), event.value());
                }
            }
        }
        return Map.copyOf(values);
    }

    /** Starts playback when a later trace tick is available. */
    public void play() {
        if (trace != null && !trace.ticks().isEmpty() && currentTick < lastTick()) {
            setPlaying(true);
        }
    }

    /** Pauses playback. */
    public void pause() {
        setPlaying(false);
    }

    /** Advances to the next available trace tick and pauses playback. */
    public void stepForward() {
        pause();
        moveForward();
    }

    /** Advances one timeline tick without pausing, or stops at the final tick. */
    public void advance() {
        if (playing && !moveForward()) {
            pause();
        }
    }

    /** Moves to the previous available trace tick and pauses playback. */
    public void stepBack() {
        pause();
        if (trace == null) {
            return;
        }
        int previousTick = 0;
        for (int tick : timelineTicks()) {
            if (tick >= currentTick) {
                break;
            }
            previousTick = tick;
        }
        setCurrentTick(previousTick);
    }

    /** Rewinds playback to tick zero and stops it. */
    public void restart() {
        setCurrentTick(0);
        pause();
    }

    /** Changes playback speed to a finite positive multiplier. */
    public void setSpeed(double speed) {
        if (!Double.isFinite(speed) || speed <= 0.0) {
            throw new IllegalArgumentException("Playback speed must be finite and greater than zero.");
        }
        this.speed = speed;
        speedState.set(speed);
    }

    private int lastTick() {
        List<Integer> ticks = timelineTicks();
        return ticks.isEmpty() ? 0 : ticks.get(ticks.size() - 1);
    }

    private boolean moveForward() {
        for (int tick : timelineTicks()) {
            if (tick > currentTick) {
                setCurrentTick(tick);
                return true;
            }
        }
        return false;
    }

    private List<Integer> timelineTicks() {
        if (trace == null) {
            return List.of();
        }
        TreeSet<Integer> ticks = new TreeSet<>();
        trace.ticks().forEach(tick -> ticks.add(tick.tick()));
        trace.narrationEntries().forEach(entry -> ticks.add(entry.tick()));
        return new ArrayList<>(ticks);
    }

    private void setCurrentTick(int tick) {
        currentTick = tick;
        currentTickState.set(tick);
        updateNarration();
    }

    private void setPlaying(boolean playing) {
        this.playing = playing;
        playingState.set(playing);
    }

    private void updateNarration() {
        if (trace == null) {
            currentNarrationState.set(null);
            return;
        }
        NarrationEntry current = null;
        for (NarrationEntry entry : trace.narrationEntries()) {
            if (entry.tick() > currentTick) {
                break;
            }
            current = entry;
        }
        currentNarrationState.set(current);
    }
}
