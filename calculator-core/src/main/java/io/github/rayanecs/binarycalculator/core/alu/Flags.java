package io.github.rayanecs.binarycalculator.core.alu;

/** The carry, overflow, zero, and negative flags produced by an ALU operation. */
public record Flags(boolean carry, boolean overflow, boolean zero, boolean negative) {
}
