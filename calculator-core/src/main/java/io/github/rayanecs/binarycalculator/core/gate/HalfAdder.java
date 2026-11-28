package io.github.rayanecs.binarycalculator.core.gate;

import io.github.rayanecs.binarycalculator.core.trace.TraceEvent;
import java.util.List;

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

    static AdderResult addTraced(
            boolean a,
            boolean b,
            String idPrefix,
            String aWireId,
            String bWireId,
            String sumWireId,
            String carryWireId,
            int tick,
            List<TraceEvent> events) {
        TraceEvent sum = Gate.XOR.evaluateAndTrace(
                idPrefix + ".xor", List.of(aWireId, bWireId), sumWireId, tick, a, b);
        TraceEvent carry = Gate.AND.evaluateAndTrace(
                idPrefix + ".and", List.of(aWireId, bWireId), carryWireId, tick, a, b);
        events.add(sum);
        events.add(carry);
        return new AdderResult(sum.value(), carry.value());
    }
}
