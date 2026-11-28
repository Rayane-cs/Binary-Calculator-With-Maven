# Binary Calculator With Maven

A JavaFX desktop calculator project organized as a Maven multi-module build. Its core currently
supports gate-based 16-bit addition, two's-complement subtraction, hardware array
multiplication, and shift-and-subtract division with modulo in signed and unsigned modes.
Results include carry, overflow, zero, and negative flags; division returns two truncated
fractional bits and the integer remainder. Arithmetic results include a deterministic trace
and narration. Calculator input, settings, and playback state live in scene-graph-free view
models, with clipboard access behind an interface. The main view has 16 editable bit cells per
operand, grouped by four, with decimal equivalents, result and carry cells, flags, and light and
dark themes. Compute opens a trace-driven circuit view with gate schematics, signal values,
narration, flags, and playback controls for addition, subtraction, multiplication, division, and
modulo.

## Prerequisites

- JDK 25 or newer. JavaFX 27 requires JDK 25 or newer.

## Build and test

```bat
mvnw.cmd clean verify
```

## Run

```bat
run.cmd
```

## Modules

- `calculator-core` — pure Java calculation engine.
- `calculator-ui` — JavaFX desktop application.
- `calculator-bdd` — Cucumber scenarios run through the JUnit Platform Suite.
