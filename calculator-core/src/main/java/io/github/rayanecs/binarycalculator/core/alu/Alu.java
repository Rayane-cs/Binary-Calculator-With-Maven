package io.github.rayanecs.binarycalculator.core.alu;

import io.github.rayanecs.binarycalculator.core.gate.ArrayMultiplier;
import io.github.rayanecs.binarycalculator.core.gate.Divider;
import io.github.rayanecs.binarycalculator.core.gate.RippleCarryAdder;
import java.util.Objects;
import java.util.Optional;

/** Executes supported arithmetic operations using the core gate network. */
public final class Alu {
    private Alu() {
    }

    /** Executes one supported 16-bit arithmetic operation. */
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
        if ("/".equals(operator) || "%".equals(operator)) {
            Divider.Result division = Divider.divide(a, b, mode);
            boolean modulo = "%".equals(operator);
            BitWord word = modulo ? division.remainder() : division.quotient();
            Flags flags = new Flags(false, !modulo && division.overflow(), word.isZero(), word.mostSignificantBit());
            Optional<AluResult.DivisionDetails> details = modulo
                    ? Optional.empty()
                    : Optional.of(new AluResult.DivisionDetails(division.remainder(), division.fractionalBits()));
            return new AluResult(word, false, flags, division.trace(), details);
        }
        boolean subtraction = "-".equals(operator);
        if (!subtraction && !"+".equals(operator)) {
            throw new IllegalArgumentException(
                    "Only addition (+), subtraction (-), multiplication (*), division (/), and modulo (%) are supported.");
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
