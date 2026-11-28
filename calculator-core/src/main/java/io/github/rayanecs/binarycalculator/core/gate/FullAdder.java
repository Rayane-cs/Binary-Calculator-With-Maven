package io.github.rayanecs.binarycalculator.core.gate;

import io.github.rayanecs.binarycalculator.core.trace.TraceEvent;
import java.util.List;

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

    static AdderResult addTraced(
            boolean a,
            boolean b,
            boolean carryIn,
            int position,
            String bWirePrefix,
            int parallelGateTick,
            int tick,
            List<TraceEvent> events) {
        String prefix = "fa[" + position + "]";
        String aWireId = "a[" + position + "]";
        String bWireId = bWirePrefix + "[" + position + "]";
        String carryInWireId = "carry[" + position + "]";
        String propagateWireId = prefix + ".propagate";
        String generateWireId = prefix + ".generate";
        String sumWireId = "sum[" + position + "]";
        String carryTermWireId = prefix + ".carry-term";

        AdderResult first = HalfAdder.addTraced(
                a,
                b,
                prefix + ".propagate",
                aWireId,
                bWireId,
                propagateWireId,
                generateWireId,
                parallelGateTick,
                events);
        AdderResult second = HalfAdder.addTraced(
                first.sum(),
                carryIn,
                prefix + ".sum",
                propagateWireId,
                carryInWireId,
                sumWireId,
                carryTermWireId,
                tick,
                events);
        String carryOutWireId = "carry[" + (position + 1) + "]";
        TraceEvent carryOut = Gate.OR.evaluateAndTrace(
                prefix + ".carry-or",
                List.of(generateWireId, carryTermWireId),
                carryOutWireId,
                tick,
                first.carry(),
                second.carry());
        events.add(carryOut);
        return new AdderResult(second.sum(), carryOut.value());
    }
}
