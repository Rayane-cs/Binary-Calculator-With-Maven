package io.github.rayanecs.binarycalculator.core.gate;

/** The sum bit and carry signal emitted by an adder cell. */
public record AdderResult(boolean sum, boolean carry) {
}
