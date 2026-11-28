package io.github.rayanecs.binarycalculator.core.alu;

import io.github.rayanecs.binarycalculator.core.trace.Trace;
import java.util.Objects;

/** The 16-bit result, optional carry cell, and flags from an ALU operation. */
public record AluResult(BitWord result, boolean carryCell, Flags flags, Trace trace) {
    /** Creates an immutable ALU result. */
    public AluResult {
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(flags, "flags");
        Objects.requireNonNull(trace, "trace");
    }
}
