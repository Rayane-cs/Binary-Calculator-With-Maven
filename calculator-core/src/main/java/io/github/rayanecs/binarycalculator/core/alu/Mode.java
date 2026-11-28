package io.github.rayanecs.binarycalculator.core.alu;

/** Selects signed two's-complement or unsigned interpretation for arithmetic flags. */
public enum Mode {
    /** Interprets the most significant bit as a sign bit. */
    SIGNED,

    /** Interprets every bit as part of a non-negative value. */
    UNSIGNED
}
