package io.github.rayanecs.binarycalculator.core.gate;

import io.github.rayanecs.binarycalculator.core.trace.TraceEvent;
import java.util.List;
import java.util.Objects;

/** A primitive Boolean logic gate. */
public enum Gate {
    /** Two-input conjunction. */
    AND(2),

    /** Two-input disjunction. */
    OR(2),

    /** Two-input exclusive disjunction. */
    XOR(2),

    /** One-input inversion. */
    NOT(1);

    private final int inputCount;

    Gate(int inputCount) {
        this.inputCount = inputCount;
    }

    /** Evaluates this gate with the required number of input signals. */
    public boolean evaluate(boolean... inputs) {
        if (inputs.length != inputCount) {
            throw new IllegalArgumentException(name() + " requires " + inputCount + " input signal(s).");
        }

        return switch (this) {
            case AND -> inputs[0] && inputs[1];
            case OR -> inputs[0] || inputs[1];
            case XOR -> inputs[0] ^ inputs[1];
            case NOT -> !inputs[0];
        };
    }

    /** Evaluates this gate and records its input and output wires in a trace event. */
    public TraceEvent evaluateAndTrace(
            String id, List<String> inputWireIds, String outputWireId, int tick, boolean... inputs) {
        Objects.requireNonNull(inputWireIds, "inputWireIds");
        if (inputWireIds.size() != inputCount) {
            throw new IllegalArgumentException(name() + " requires one wire id per input signal.");
        }
        return new TraceEvent(
                id,
                TraceEvent.GateType.valueOf(name()),
                inputWireIds,
                outputWireId,
                evaluate(inputs),
                tick);
    }
}
