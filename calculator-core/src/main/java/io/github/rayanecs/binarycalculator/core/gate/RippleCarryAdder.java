package io.github.rayanecs.binarycalculator.core.gate;

import io.github.rayanecs.binarycalculator.core.alu.BitWord;
import io.github.rayanecs.binarycalculator.core.trace.NarrationEntry;
import io.github.rayanecs.binarycalculator.core.trace.Trace;
import io.github.rayanecs.binarycalculator.core.trace.TraceEvent;
import io.github.rayanecs.binarycalculator.core.trace.TraceEvent.GateType;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Adds two 16-bit words with 16 chained full-adder cells. */
public final class RippleCarryAdder {
    private RippleCarryAdder() {
    }

    /** Adds two words from least significant bit to most significant bit. */
    public static Result add(BitWord a, BitWord b, boolean carryIn) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");

        List<NarrationEntry> narration = new ArrayList<>();
        narration.add(loadNarration(a, b, carryIn));
        return addTraced(a, b, carryIn, "b", 1, 0, inputEvents(a, b, carryIn), narration);
    }

    /** Subtracts two words as A + NOT(B) + 1 through the same ripple-carry cells. */
    public static Result subtract(BitWord a, BitWord b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");

        List<TraceEvent> events = inputEvents(a, b, true);
        List<NarrationEntry> narration = new ArrayList<>();
        narration.add(loadNarration(a, b, true));

        boolean[] invertedBits = new boolean[BitWord.WIDTH];
        for (int position = 0; position < BitWord.WIDTH; position++) {
            String bWireId = "b[" + position + "]";
            String invertedWireId = "not-b[" + position + "]";
            TraceEvent inversion = Gate.NOT.evaluateAndTrace(
                    "invert-b[" + position + "]", List.of(bWireId), invertedWireId, 1, b.bitAt(position));
            invertedBits[position] = inversion.value();
            events.add(inversion);
        }
        narration.add(new NarrationEntry(
                1,
                NarrationEntry.Phase.INVERT,
                "Invert all 16 bits of B with NOT gates, then add 1 through the ripple-carry adder."));

        return addTraced(
                a,
                BitWord.fromLeastSignificantFirst(invertedBits),
                true,
                "not-b",
                2,
                1,
                events,
                narration);
    }

    static Difference subtractWithoutTrace(BitWord a, BitWord b) {
        boolean[] difference = new boolean[BitWord.WIDTH];
        boolean carry = true;
        for (int position = 0; position < BitWord.WIDTH; position++) {
            AdderResult cell = FullAdder.add(
                    a.bitAt(position), Gate.NOT.evaluate(b.bitAt(position)), carry);
            difference[position] = cell.sum();
            carry = cell.carry();
        }
        return new Difference(BitWord.fromLeastSignificantFirst(difference), carry);
    }

    private static Result addTraced(
            BitWord a,
            BitWord b,
            boolean carryIn,
            String bWirePrefix,
            int parallelGateTick,
            int tickOffset,
            List<TraceEvent> events,
            List<NarrationEntry> narration) {
        boolean[] sumBits = new boolean[BitWord.WIDTH];
        boolean carry = carryIn;
        boolean carryIntoMostSignificantBit = false;
        for (int position = 0; position < BitWord.WIDTH; position++) {
            if (position == BitWord.WIDTH - 1) {
                carryIntoMostSignificantBit = carry;
            }
            boolean aBit = a.bitAt(position);
            boolean bBit = b.bitAt(position);
            boolean carryInBit = carry;
            AdderResult cell = FullAdder.addTraced(
                    aBit,
                    bBit,
                    carryInBit,
                    "fa[" + position + "]",
                    "a[" + position + "]",
                    bWirePrefix + "[" + position + "]",
                    "carry[" + position + "]",
                    "sum[" + position + "]",
                    "carry[" + (position + 1) + "]",
                    parallelGateTick,
                    tickOffset + position + 1,
                    events);
            sumBits[position] = cell.sum();
            carry = cell.carry();
            narration.add(new NarrationEntry(
                    tickOffset + position + 1,
                    NarrationEntry.Phase.ADD,
                    additionNarration(aBit, bBit, carryInBit, cell.sum(), cell.carry())));
        }

        BitWord word = BitWord.fromLeastSignificantFirst(sumBits);
        narration.add(new NarrationEntry(
                tickOffset + BitWord.WIDTH,
                NarrationEntry.Phase.RESULT,
                "Result is " + word.toBinaryString() + ", carry " + bitText(carry) + "."));
        return new Result(word, carryIntoMostSignificantBit, carry, Trace.fromEvents(events, narration));
    }

    private static List<TraceEvent> inputEvents(BitWord a, BitWord b, boolean carryIn) {
        List<TraceEvent> events = new ArrayList<>();
        for (int position = 0; position < BitWord.WIDTH; position++) {
            String aWireId = "a[" + position + "]";
            String bWireId = "b[" + position + "]";
            events.add(new TraceEvent("input." + aWireId, GateType.INPUT, List.of(), aWireId, a.bitAt(position), 0));
            events.add(new TraceEvent("input." + bWireId, GateType.INPUT, List.of(), bWireId, b.bitAt(position), 0));
        }
        events.add(new TraceEvent("input.carry[0]", GateType.INPUT, List.of(), "carry[0]", carryIn, 0));
        return events;
    }

    private static String additionNarration(boolean a, boolean b, boolean carryIn, boolean sum, boolean carryOut) {
        String total = carryOut ? "1" + bitText(sum) : bitText(sum);
        return bitText(a) + " + " + bitText(b) + (carryIn ? " + 1" : "") + " = " + total + " -> write "
                + bitText(sum) + ", carry " + bitText(carryOut);
    }

    private static NarrationEntry loadNarration(BitWord a, BitWord b, boolean carryIn) {
        return new NarrationEntry(
                0,
                NarrationEntry.Phase.LOAD,
                "Loaded A=" + a.toFixedWidthBinary() + ", B=" + b.toFixedWidthBinary() + ", carry-in="
                        + bitText(carryIn) + ".");
    }

    private static String bitText(boolean bit) {
        return bit ? "1" : "0";
    }

    /** The sum word and carry signals from a 16-bit ripple-carry addition. */
    public record Result(BitWord word, boolean carryIntoMostSignificantBit, boolean carryOut, Trace trace) {
        /** Returns signed two's-complement overflow from the sign-bit carry transition. */
        public boolean signedOverflow() {
            return carryIntoMostSignificantBit ^ carryOut;
        }
    }

    record Difference(BitWord word, boolean noBorrow) {
    }
}
