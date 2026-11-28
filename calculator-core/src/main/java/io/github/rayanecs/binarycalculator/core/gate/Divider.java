package io.github.rayanecs.binarycalculator.core.gate;

import io.github.rayanecs.binarycalculator.core.alu.BitWord;
import io.github.rayanecs.binarycalculator.core.alu.Mode;
import io.github.rayanecs.binarycalculator.core.trace.NarrationEntry;
import io.github.rayanecs.binarycalculator.core.trace.Trace;
import io.github.rayanecs.binarycalculator.core.trace.TraceEvent;
import io.github.rayanecs.binarycalculator.core.trace.TraceEvent.GateType;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Divides 16-bit words with a restoring shift-and-subtract circuit. */
public final class Divider {
    private static final int FIXED_WIDTH = BitWord.WIDTH + 2;

    private Divider() {
    }

    /** Returns the fixed-point quotient, integer remainder, overflow flag, and summary trace. */
    public static Result divide(BitWord dividend, BitWord divisor, Mode mode) {
        Objects.requireNonNull(dividend, "dividend");
        Objects.requireNonNull(divisor, "divisor");
        Objects.requireNonNull(mode, "mode");
        if (divisor.isZero()) {
            throw new ArithmeticException("Division by zero.");
        }

        boolean signed = mode == Mode.SIGNED;
        boolean negativeDividend = signed && dividend.mostSignificantBit();
        boolean negativeDivisor = signed && divisor.mostSignificantBit();
        boolean negativeQuotient = negativeDividend != negativeDivisor;
        BitWord dividendMagnitude = magnitude(dividend, negativeDividend);
        BitWord divisorMagnitude = magnitude(divisor, negativeDivisor);

        boolean[] quotientBits = new boolean[BitWord.WIDTH];
        BitWord remainder = BitWord.zero();
        for (int position = BitWord.WIDTH - 1; position >= 0; position--) {
            Shifted shifted = shiftLeft(remainder, dividendMagnitude.bitAt(position));
            Step step = subtractIfPossible(shifted.word(), shifted.highBit(), divisorMagnitude);
            remainder = step.remainder();
            quotientBits[position] = step.accepted();
        }

        BitWord integerRemainder = remainder;
        boolean[] fractionalBits = new boolean[2];
        for (int position = 0; position < fractionalBits.length; position++) {
            Shifted shifted = shiftLeft(remainder, false);
            Step step = subtractIfPossible(shifted.word(), shifted.highBit(), divisorMagnitude);
            remainder = step.remainder();
            fractionalBits[position] = step.accepted();
        }

        boolean[] fixedPoint = new boolean[FIXED_WIDTH];
        fixedPoint[0] = fractionalBits[1];
        fixedPoint[1] = fractionalBits[0];
        for (int position = 0; position < quotientBits.length; position++) {
            fixedPoint[position + 2] = quotientBits[position];
        }
        if (negativeQuotient) {
            fixedPoint = negate(fixedPoint);
        }

        boolean[] quotientWordBits = new boolean[BitWord.WIDTH];
        for (int position = 0; position < quotientWordBits.length; position++) {
            quotientWordBits[position] = fixedPoint[position + 2];
        }
        BitWord quotient = BitWord.fromLeastSignificantFirst(quotientWordBits);
        BitWord signedRemainder = magnitude(integerRemainder, negativeDividend);
        String fractionalString = bitText(fixedPoint[1]) + bitText(fixedPoint[0]);
        boolean overflow = signed && !negativeQuotient && quotientBits[BitWord.WIDTH - 1];
        Trace trace = summaryTrace(dividend, divisor, quotient, fractionalString, signedRemainder);
        return new Result(quotient, fractionalString, signedRemainder, overflow, trace);
    }

    private static BitWord magnitude(BitWord word, boolean negative) {
        if (!negative) {
            return word;
        }
        boolean[] magnitude = new boolean[BitWord.WIDTH];
        boolean carry = true;
        for (int position = 0; position < magnitude.length; position++) {
            AdderResult cell = HalfAdder.add(Gate.NOT.evaluate(word.bitAt(position)), carry);
            magnitude[position] = cell.sum();
            carry = cell.carry();
        }
        return BitWord.fromLeastSignificantFirst(magnitude);
    }

    private static boolean[] negate(boolean[] bits) {
        boolean[] result = new boolean[bits.length];
        boolean carry = true;
        for (int position = 0; position < bits.length; position++) {
            AdderResult cell = HalfAdder.add(Gate.NOT.evaluate(bits[position]), carry);
            result[position] = cell.sum();
            carry = cell.carry();
        }
        return result;
    }

    private static Shifted shiftLeft(BitWord word, boolean lowBit) {
        boolean[] shifted = new boolean[BitWord.WIDTH];
        shifted[0] = lowBit;
        for (int position = 1; position < shifted.length; position++) {
            shifted[position] = word.bitAt(position - 1);
        }
        return new Shifted(BitWord.fromLeastSignificantFirst(shifted), word.mostSignificantBit());
    }

    private static Step subtractIfPossible(BitWord partial, boolean highBit, BitWord divisor) {
        RippleCarryAdder.Difference difference = RippleCarryAdder.subtractWithoutTrace(partial, divisor);
        boolean accepted = highBit || difference.noBorrow();
        return new Step(accepted ? difference.word() : partial, accepted);
    }

    private static Trace summaryTrace(
            BitWord dividend, BitWord divisor, BitWord quotient, String fractionalBits, BitWord remainder) {
        List<TraceEvent> events = new ArrayList<>();
        for (int position = 0; position < BitWord.WIDTH; position++) {
            String dividendWire = "dividend[" + position + "]";
            String divisorWire = "divisor[" + position + "]";
            events.add(new TraceEvent(
                    "input." + dividendWire,
                    GateType.INPUT,
                    List.of(),
                    dividendWire,
                    dividend.bitAt(position),
                    0));
            events.add(new TraceEvent(
                    "input." + divisorWire,
                    GateType.INPUT,
                    List.of(),
                    divisorWire,
                    divisor.bitAt(position),
                    0));
        }
        String display = quotient.toBinaryString() + "." + fractionalBits;
        List<NarrationEntry> narration = List.of(
                new NarrationEntry(
                        0,
                        NarrationEntry.Phase.LOAD,
                        "Loaded dividend=" + dividend.toFixedWidthBinary() + " and divisor="
                                + divisor.toFixedWidthBinary() + "."),
                new NarrationEntry(
                        1,
                        NarrationEntry.Phase.DIVIDE,
                        "Quotient " + display + ", remainder " + remainder.toBinaryString() + "."),
                new NarrationEntry(
                        2,
                        NarrationEntry.Phase.RESULT,
                        "Division result is " + display + "."));
        return Trace.fromEvents(events, narration);
    }

    private static String bitText(boolean bit) {
        return bit ? "1" : "0";
    }

    /** The quotient integer field, two fractional bits, signed remainder, overflow, and trace. */
    public record Result(BitWord quotient, String fractionalBits, BitWord remainder, boolean overflow, Trace trace) {
        /** Creates an immutable divider result. */
        public Result {
            Objects.requireNonNull(quotient, "quotient");
            Objects.requireNonNull(fractionalBits, "fractionalBits");
            Objects.requireNonNull(remainder, "remainder");
            Objects.requireNonNull(trace, "trace");
        }
    }

    private record Shifted(BitWord word, boolean highBit) {
    }

    private record Step(BitWord remainder, boolean accepted) {
    }
}
