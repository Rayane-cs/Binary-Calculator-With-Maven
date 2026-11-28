package io.github.rayanecs.binarycalculator.core.trace;

import java.util.List;
import java.util.Objects;

/** One deterministic signal event produced by a gate or input wire. */
public record TraceEvent(
        String id, GateType gateType, List<String> inputWireIds, String outputWireId, boolean value, int tick) {
    /** Creates an immutable trace event. */
    public TraceEvent {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(gateType, "gateType");
        inputWireIds = List.copyOf(inputWireIds);
        Objects.requireNonNull(outputWireId, "outputWireId");
        if (tick < 0) {
            throw new IllegalArgumentException("A trace tick cannot be negative.");
        }
    }

    /** Event sources available in the addition circuit. */
    public enum GateType {
        /** A loaded input signal. */
        INPUT,
        /** Two-input conjunction. */
        AND,
        /** Two-input disjunction. */
        OR,
        /** Two-input exclusive disjunction. */
        XOR,
        /** One-input inversion. */
        NOT
    }
}
