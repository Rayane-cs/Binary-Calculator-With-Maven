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

        boolean[] sumBits = new boolean[BitWord.WIDTH];
        List<TraceEvent> events = new ArrayList<>();
        List<NarrationEntry> narration = new ArrayList<>();
        for (int position = 0; position < BitWord.WIDTH; position++) {
            String aWireId = "a[" + position + "]";
            String bWireId = "b[" + position + "]";
            events.add(new TraceEvent("input." + aWireId, GateType.INPUT, List.of(), aWireId, a.bitAt(position), 0));
            events.add(new TraceEvent("input." + bWireId, GateType.INPUT, List.of(), bWireId, b.bitAt(position), 0));
        }
        events.add(new TraceEvent("input.carry[0]", GateType.INPUT, List.of(), "carry[0]", carryIn, 0));
        narration.add(new NarrationEntry(
                0,
                NarrationEntry.Phase.LOAD,
                "Loaded A=" + a.toFixedWidthBinary() + ", B=" + b.toFixedWidthBinary() + ", carry-in="
                        + bitText(carryIn) + "."));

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
                    position,
                    "a[" + position + "]",
                    "b[" + position + "]",
                    "carry[" + position + "]",
                    position + 1,
                    events);
            sumBits[position] = cell.sum();
            carry = cell.carry();
            narration.add(new NarrationEntry(
                    position + 1,
                    NarrationEntry.Phase.ADD,
                    additionNarration(aBit, bBit, carryInBit, cell.sum(), cell.carry())));
        }

        BitWord word = BitWord.fromLeastSignificantFirst(sumBits);
        narration.add(new NarrationEntry(
                BitWord.WIDTH,
                NarrationEntry.Phase.RESULT,
                "Result is " + word.toBinaryString() + ", carry " + bitText(carry) + "."));
        return new Result(word, carryIntoMostSignificantBit, carry, Trace.fromEvents(events, narration));
    }

    private static String additionNarration(boolean a, boolean b, boolean carryIn, boolean sum, boolean carryOut) {
        String total = carryOut ? "1" + bitText(sum) : bitText(sum);
        return bitText(a) + " + " + bitText(b) + (carryIn ? " + 1" : "") + " = " + total + " -> write "
                + bitText(sum) + ", carry " + bitText(carryOut);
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
}
