package io.github.rayanecs.binarycalculator.core.alu;

import io.github.rayanecs.binarycalculator.core.trace.Trace;
import java.util.Objects;
import java.util.Optional;

/** The 16-bit result, optional carry cell, and flags from an ALU operation. */
public record AluResult(
        BitWord result,
        boolean carryCell,
        Flags flags,
        Trace trace,
        Optional<DivisionDetails> divisionDetails) {
    /** Creates an ALU result without division details. */
    public AluResult(BitWord result, boolean carryCell, Flags flags, Trace trace) {
        this(result, carryCell, flags, trace, Optional.empty());
    }

    /** Creates an immutable ALU result. */
    public AluResult {
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(flags, "flags");
        Objects.requireNonNull(trace, "trace");
        Objects.requireNonNull(divisionDetails, "divisionDetails");
    }

    /** Fractional bits and integer remainder returned by division. */
    public record DivisionDetails(BitWord remainder, String fractionalBits) {
        /** Creates immutable division details. */
        public DivisionDetails {
            Objects.requireNonNull(remainder, "remainder");
            Objects.requireNonNull(fractionalBits, "fractionalBits");
            if (fractionalBits.length() != 2) {
                throw new IllegalArgumentException("A division result must contain exactly two fractional bits.");
            }
        }
    }
}
