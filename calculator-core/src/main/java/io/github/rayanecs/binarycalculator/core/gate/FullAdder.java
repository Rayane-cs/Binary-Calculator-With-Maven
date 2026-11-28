package io.github.rayanecs.binarycalculator.core.gate;

/** Adds two one-bit signals and a carry-in using gate primitives and half adders. */
public final class FullAdder {
    private FullAdder() {
    }

    /** Adds two input bits and a carry-in, returning a sum bit and carry-out. */
    public static AdderResult add(boolean a, boolean b, boolean carryIn) {
        AdderResult first = HalfAdder.add(a, b);
        AdderResult second = HalfAdder.add(first.sum(), carryIn);
        boolean carry = Gate.OR.evaluate(first.carry(), second.carry());
        return new AdderResult(second.sum(), carry);
    }
}
