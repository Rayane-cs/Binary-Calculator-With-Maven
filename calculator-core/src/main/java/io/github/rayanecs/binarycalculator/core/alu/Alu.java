package io.github.rayanecs.binarycalculator.core.alu;

import io.github.rayanecs.binarycalculator.core.gate.RippleCarryAdder;
import io.github.rayanecs.binarycalculator.core.gate.ArrayMultiplier;
import java.util.Objects;

/** Executes supported arithmetic operations using the core gate network. */
public final class Alu {
    private Alu() {
    }

    /** Executes 16-bit addition or two's-complement subtraction. */
    public static AluResult execute(BitWord a, BitWord b, String operator, Mode mode) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(mode, "mode");
        if ("*".equals(operator)) {
            ArrayMultiplier.Result product = ArrayMultiplier.multiply(a, b, mode);
            Flags flags = new Flags(
                    product.carryOut(),
                    product.overflow(),
                    product.word().isZero(),
                    product.word().mostSignificantBit());
            return new AluResult(product.word(), product.carryOut(), flags, product.trace());
        }
        boolean subtraction = "-".equals(operator);
        if (!subtraction && !"+".equals(operator)) {
            throw new IllegalArgumentException(
                    "Only addition (+), subtraction (-), and multiplication (*) are currently supported.");
        }

        RippleCarryAdder.Result result = subtraction
                ? RippleCarryAdder.subtract(a, b)
                : RippleCarryAdder.add(a, b, false);
        return new AluResult(result.word(), result.carryOut(), flagsFor(result, mode, subtraction), result.trace());
    }

    private static Flags flagsFor(RippleCarryAdder.Result result, Mode mode, boolean subtraction) {
        boolean overflow;
        if (mode == Mode.UNSIGNED) {
            overflow = subtraction ? !result.carryOut() : result.carryOut();
        } else {
            overflow = result.signedOverflow();
        }
        return new Flags(result.carryOut(), overflow, result.word().isZero(), result.word().mostSignificantBit());
    }
}
