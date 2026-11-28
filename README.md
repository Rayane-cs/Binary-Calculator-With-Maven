# Binary Calculator With Maven

A JavaFX desktop calculator project organized as a Maven multi-module build. The current
application is an empty, resizable window that provides the starting point for future work.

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
