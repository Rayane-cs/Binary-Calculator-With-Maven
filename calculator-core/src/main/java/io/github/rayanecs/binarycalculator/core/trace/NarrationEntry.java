package io.github.rayanecs.binarycalculator.core.trace;

import java.util.Objects;

/** One plain-English explanation associated with an animation tick. */
public record NarrationEntry(int tick, Phase phase, String text) {
    /** Creates a narration entry for the specified trace phase. */
    public NarrationEntry {
        if (tick < 0) {
            throw new IllegalArgumentException("A narration tick cannot be negative.");
        }
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(text, "text");
    }

    /** Phases emitted by the current arithmetic traces. */
    public enum Phase {
        /** The operand and carry-in signals are loaded. */
        LOAD,
        /** The second operand is inverted for subtraction. */
        INVERT,
        /** The multiplier inputs are combined by the AND matrix. */
        PARTIAL_PRODUCTS,
        /** One shifted partial-product row is added to the running product. */
        SUM_ROWS,
        /** A quotient, fractional bits, and remainder are summarized. */
        DIVIDE,
        /** One full-adder column is evaluated. */
        ADD,
        /** The 16-bit result and final carry are available. */
        RESULT
    }
}
