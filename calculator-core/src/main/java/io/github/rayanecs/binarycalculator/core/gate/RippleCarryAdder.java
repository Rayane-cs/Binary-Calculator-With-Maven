package io.github.rayanecs.binarycalculator.core.gate;

import io.github.rayanecs.binarycalculator.core.alu.BitWord;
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
        boolean carry = carryIn;
        boolean carryIntoMostSignificantBit = false;
        for (int position = 0; position < BitWord.WIDTH; position++) {
            if (position == BitWord.WIDTH - 1) {
                carryIntoMostSignificantBit = carry;
            }
            AdderResult cell = FullAdder.add(a.bitAt(position), b.bitAt(position), carry);
            sumBits[position] = cell.sum();
            carry = cell.carry();
        }

        return new Result(BitWord.fromLeastSignificantFirst(sumBits), carryIntoMostSignificantBit, carry);
    }

    /** The sum word and carry signals from a 16-bit ripple-carry addition. */
    public record Result(BitWord word, boolean carryIntoMostSignificantBit, boolean carryOut) {
        /** Returns signed two's-complement overflow from the sign-bit carry transition. */
        public boolean signedOverflow() {
            return carryIntoMostSignificantBit ^ carryOut;
        }
    }
}
