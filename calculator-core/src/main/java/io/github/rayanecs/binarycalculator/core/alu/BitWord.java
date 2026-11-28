package io.github.rayanecs.binarycalculator.core.alu;

import java.util.Arrays;
import java.util.Objects;

/** An immutable, fixed-width 16-bit word stored least-significant bit first. */
public final class BitWord {
    /** The number of bits in every word. */
    public static final int WIDTH = 16;

    private static final BitWord ZERO = new BitWord(new boolean[WIDTH]);

    private final boolean[] bits;

    private BitWord(boolean[] bits) {
        this.bits = bits.clone();
    }

    /** Returns the all-zero word. */
    public static BitWord zero() {
        return ZERO;
    }

    /**
     * Parses up to 16 binary digits and pads them on the left with zeros.
     * An empty string represents zero.
     *
     * @param binary binary digits, or an empty string
     * @return the corresponding 16-bit word
     * @throws IllegalArgumentException if the input is too long or contains another character
     */
    public static BitWord fromBinary(String binary) {
        Objects.requireNonNull(binary, "binary");
        if (binary.length() > WIDTH) {
            throw new IllegalArgumentException("A binary word cannot exceed 16 bits.");
        }

        boolean[] bits = new boolean[WIDTH];
        for (int bit = 0; bit < binary.length(); bit++) {
            char digit = binary.charAt(binary.length() - 1 - bit);
            if (digit == '1') {
                bits[bit] = true;
            } else if (digit != '0') {
                throw new IllegalArgumentException("Binary input can contain only 0 and 1.");
            }
        }
        return new BitWord(bits);
    }

    /**
     * Creates a word from exactly 16 bits ordered from least significant to most significant.
     *
     * @param leastSignificantFirst the bit values to copy
     * @return a new immutable word
     * @throws IllegalArgumentException if the array does not contain exactly 16 bits
     */
    public static BitWord fromLeastSignificantFirst(boolean[] leastSignificantFirst) {
        Objects.requireNonNull(leastSignificantFirst, "leastSignificantFirst");
        if (leastSignificantFirst.length != WIDTH) {
            throw new IllegalArgumentException("A bit word must contain exactly 16 bits.");
        }
        return new BitWord(leastSignificantFirst);
    }

    /** Returns the bit at the zero-based position, where position zero is the least significant bit. */
    public boolean bitAt(int position) {
        if (position < 0 || position >= WIDTH) {
            throw new IndexOutOfBoundsException("Bit position must be between 0 and 15.");
        }
        return bits[position];
    }

    /** Returns whether every bit in this word is zero. */
    public boolean isZero() {
        for (boolean bit : bits) {
            if (bit) {
                return false;
            }
        }
        return true;
    }

    /** Returns the most significant bit. */
    public boolean mostSignificantBit() {
        return bits[WIDTH - 1];
    }

    /** Returns all 16 bits from most significant to least significant. */
    public String toFixedWidthBinary() {
        StringBuilder binary = new StringBuilder(WIDTH);
        for (int position = WIDTH - 1; position >= 0; position--) {
            binary.append(bits[position] ? '1' : '0');
        }
        return binary.toString();
    }

    /** Returns the binary value with leading zeros trimmed, keeping zero as {@code "0"}. */
    public String toBinaryString() {
        int highestSetBit = WIDTH - 1;
        while (highestSetBit >= 0 && !bits[highestSetBit]) {
            highestSetBit--;
        }
        if (highestSetBit < 0) {
            return "0";
        }

        StringBuilder binary = new StringBuilder(highestSetBit + 1);
        for (int position = highestSetBit; position >= 0; position--) {
            binary.append(bits[position] ? '1' : '0');
        }
        return binary.toString();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BitWord bitWord)) {
            return false;
        }
        return Arrays.equals(bits, bitWord.bits);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(bits);
    }

    @Override
    public String toString() {
        return toFixedWidthBinary();
    }
}
