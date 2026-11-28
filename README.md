# Binary Calculator With Maven

A JavaFX desktop calculator project organized as a Maven multi-module build. Its core currently
supports gate-based 16-bit addition, two's-complement subtraction, and hardware array
multiplication in signed and unsigned modes, including carry, overflow, zero, and negative
flags. Arithmetic results include a deterministic per-gate trace and narration. Division,
modulo, and the circuit visualization are planned for later steps.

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
