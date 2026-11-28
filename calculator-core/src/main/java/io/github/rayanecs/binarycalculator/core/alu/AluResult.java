package io.github.rayanecs.binarycalculator.core.alu;

import java.util.Objects;

/** The 16-bit result, optional carry cell, and flags from an ALU operation. */
public record AluResult(BitWord result, boolean carryCell, Flags flags) {
    /** Creates an immutable ALU result. */
    public AluResult {
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(flags, "flags");
    }
}
