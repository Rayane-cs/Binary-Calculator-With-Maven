package io.github.rayanecs.binarycalculator.core.gate;

/** Adds two one-bit signals using XOR and AND gates. */
public final class HalfAdder {
    private HalfAdder() {
    }

    /** Adds two input bits without a carry-in. */
    public static AdderResult add(boolean a, boolean b) {
        boolean sum = Gate.XOR.evaluate(a, b);
        boolean carry = Gate.AND.evaluate(a, b);
        return new AdderResult(sum, carry);
    }
}
