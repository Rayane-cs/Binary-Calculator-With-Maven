package io.github.rayanecs.binarycalculator.ui.audio;

/** Synthesized sound cues for notable calculator events. */
public enum SoundCue {
    /** A short tone for a gate evaluation tick. */
    GATE_TICK(1320, 20, 0.12),
    /** A lower tone when a carry signal is produced. */
    CARRY(720, 48, 0.16),
    /** A clear tone when a result is reached. */
    RESULT(1040, 105, 0.18),
    /** A descending tone when an operation fails. */
    ERROR(310, 145, 0.18);

    private final int frequency;
    private final int durationMillis;
    private final double volume;

    SoundCue(int frequency, int durationMillis, double volume) {
        this.frequency = frequency;
        this.durationMillis = durationMillis;
        this.volume = volume;
    }

    int frequency() {
        return frequency;
    }

    int durationMillis() {
        return durationMillis;
    }

    double volume() {
        return volume;
    }
}
