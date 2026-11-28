package io.github.rayanecs.binarycalculator.ui.viewmodel;

/** Boundary for copying calculator text to the platform clipboard. */
@FunctionalInterface
public interface ClipboardPort {
    /** Copies the supplied text. */
    void copy(String text);
}
