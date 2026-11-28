package io.github.rayanecs.binarycalculator.core.alu;

import io.github.rayanecs.binarycalculator.core.gate.RippleCarryAdder;
import java.util.Objects;

/** Executes supported arithmetic operations using the core gate network. */
public final class Alu {
    private Alu() {
    }

    /** Executes 16-bit addition with a zero carry-in. */
    public static AluResult execute(BitWord a, BitWord b, String operator, Mode mode) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(mode, "mode");
        if (!"+".equals(operator)) {
            throw new IllegalArgumentException("Only addition (+) is currently supported.");
        }

        RippleCarryAdder.Result sum = RippleCarryAdder.add(a, b, false);
        return new AluResult(sum.word(), sum.carryOut(), flagsFor(sum, mode), sum.trace());
    }

    private static Flags flagsFor(RippleCarryAdder.Result sum, Mode mode) {
        boolean overflow = mode == Mode.UNSIGNED ? sum.carryOut() : sum.signedOverflow();
        return new Flags(sum.carryOut(), overflow, sum.word().isZero(), sum.word().mostSignificantBit());
    }
}
