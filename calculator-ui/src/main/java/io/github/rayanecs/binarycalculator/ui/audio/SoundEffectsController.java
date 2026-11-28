package io.github.rayanecs.binarycalculator.ui.audio;

import io.github.rayanecs.binarycalculator.core.trace.NarrationEntry;
import io.github.rayanecs.binarycalculator.core.trace.Trace;
import io.github.rayanecs.binarycalculator.core.trace.TraceEvent;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.PlaybackViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.SettingsViewModel;
import java.util.Objects;
import java.util.function.Consumer;

/** Maps trace and error state changes to optional sound cues. */
public final class SoundEffectsController {
    private final CalculatorViewModel calculator;
    private final PlaybackViewModel playback;
    private final SettingsViewModel settings;
    private final Consumer<SoundCue> output;

    /** Listens to calculator state and emits cues through the supplied sound output. */
    public SoundEffectsController(
            CalculatorViewModel calculator,
            PlaybackViewModel playback,
            SettingsViewModel settings,
            Consumer<SoundCue> output) {
        this.calculator = Objects.requireNonNull(calculator, "calculator");
        this.playback = Objects.requireNonNull(playback, "playback");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.output = Objects.requireNonNull(output, "output");
        playback.currentTickProperty().addListener((observable, previous, current) -> playTickCue());
        calculator.errorMessageProperty().addListener((observable, previous, error) -> {
            if (error != null && settings.soundEnabled()) {
                output.accept(SoundCue.ERROR);
            }
        });
    }

    private void playTickCue() {
        if (!settings.soundEnabled()) {
            return;
        }
        Trace trace = playback.trace().orElse(null);
        if (trace == null) {
            return;
        }
        if (phaseAt(playback.currentTick(), trace) == NarrationEntry.Phase.RESULT) {
            output.accept(SoundCue.RESULT);
            return;
        }
        boolean gateEvaluated = false;
        boolean carryProduced = false;
        for (TraceEvent event : playback.eventsAtCurrentTick()) {
            if (event.gateType() == TraceEvent.GateType.INPUT) {
                continue;
            }
            gateEvaluated = true;
            carryProduced |= event.outputWireId().contains("carry[") && event.value();
        }
        if (gateEvaluated) {
            output.accept(carryProduced ? SoundCue.CARRY : SoundCue.GATE_TICK);
        }
    }

    private NarrationEntry.Phase phaseAt(int tick, Trace trace) {
        NarrationEntry.Phase phase = NarrationEntry.Phase.LOAD;
        for (NarrationEntry entry : trace.narrationEntries()) {
            if (entry.tick() > tick) {
                break;
            }
            phase = entry.phase();
        }
        return phase;
    }
}
