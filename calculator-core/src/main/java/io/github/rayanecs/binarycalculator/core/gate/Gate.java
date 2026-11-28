package io.github.rayanecs.binarycalculator.core.gate;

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
}
