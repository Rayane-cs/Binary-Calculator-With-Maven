# Binary Calculator With Maven

[![CI](https://img.shields.io/badge/CI-Maven%20Verify-2088FF?logo=githubactions&logoColor=white)](.github/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

A Windows desktop calculator for 16-bit binary arithmetic that lets you follow the gate-level
work behind each answer. Choose signed or unsigned mode, enter two words, and replay the
deterministic trace through the calculator's gates and adders.

## Demo

![Demo GIF placeholder. Replace with a recording of the application before release.](docs/screenshots/demo-placeholder.gif)

The image above is a clearly marked placeholder, not a recording of the application.

## Features

- 16-bit addition, subtraction, multiplication, division, and modulo.
- Signed two's-complement and unsigned modes, with C, V, Z, and N flags.
- Gate-based arithmetic: ripple-carry addition, two's-complement subtraction, an array
  multiplier, and a shift-and-subtract divider.
- A deterministic trace with gate signals, phase narration, and playback controls.
- Light and dark themes, adjustable playback speed, keyboard input, and synthesized sound.
- A resizable JavaFX interface with accessible control names and visible focus states.

## How it works

`calculator-core` evaluates operations from bit words, gates, adders, and shifts. It returns an
immutable result and trace. `calculator-ui` displays the inputs and replays that trace in the
circuit view; the UI does not recalculate the answer. The Cucumber scenarios in
`calculator-bdd` exercise the view-models and arithmetic through the same module APIs.

### Learn how it works

For a beginner-friendly, code-by-code walkthrough of BDD using addition, read
[BDD_EXPLAINED.md](BDD_EXPLAINED.md).

## Screenshots

There are no genuine application screenshots in this checkout yet. Add captures of the
calculator and circuit views under `docs/screenshots/` and embed them here after recording the
running application. The demo placeholder above is not an application screenshot.

## Technology

| Area | Choice |
| --- | --- |
| Language | Java 25 (current compiler release target) |
| Desktop UI | JavaFX 27.0.1 |
| Build | Maven Wrapper, Maven 3.10.2 |
| BDD | Cucumber-JVM 7.33.0 |
| Unit tests | JUnit 5.14.2 |
| Packaging | Maven Shade Plugin 3.6.2 |

## Getting started

### Prerequisites

- Windows 10 or newer.
- JDK 25 or newer on `PATH` (`java -version` should report the installed JDK), matching the
  current compiler release target.
- An internet connection for the first Maven Wrapper dependency download.

### Run the application

From the repository root:

```bat
run.cmd
```

The script builds and installs `calculator-core`, then starts the JavaFX application.

### Build and run the JAR

```bat
mvnw.cmd -DskipTests package
java -jar calculator-ui\target\calculator-ui-0.1.0-SNAPSHOT.jar
```

The shaded JAR includes the JavaFX dependencies and a launcher manifest. It is Windows-specific
because it contains the JavaFX native libraries selected for Windows. The filename drops the
`-SNAPSHOT` suffix after preparing a release version.

### Run the checks

```bat
mvnw.cmd -pl calculator-bdd -am test
mvnw.cmd clean verify
```

The CI workflow also runs `mvnw verify` and uploads the Cucumber HTML report as a build artifact.

## Project structure

```text
.
├── calculator-core/       # Pure Java gates, arithmetic, flags, and traces
├── calculator-ui/         # JavaFX views, view-models, playback, sound, and themes
├── calculator-bdd/        # Cucumber features, step definitions, and oracle checks
├── docs/
│   ├── adr/               # Architecture decisions
│   ├── diagrams/          # Mermaid sources and PNG/SVG exports
│   └── screenshots/       # Demo placeholder and future app captures
├── .github/workflows/     # GitHub Actions verification
├── mvnw, mvnw.cmd         # Maven Wrapper entry points
└── run.cmd                # Build and launch the desktop app
```

## Scenarios (generated from the feature files)

This list mirrors the current `Feature`, `Scenario`, and `Scenario Outline` headings in
`calculator-bdd/src/test/resources/features/`.

<!-- BEGIN GENERATED SCENARIO LIST -->
- [addition.feature](calculator-bdd/src/test/resources/features/addition.feature) — Binary addition
  - Add binary values in a selected mode (Scenario Outline)
- [desktop-shell.feature](calculator-bdd/src/test/resources/features/desktop-shell.feature) — JavaFX desktop shell
  - The default window has the expected title and size
- [division.feature](calculator-bdd/src/test/resources/features/division.feature) — Binary division
  - Divide binary values in a selected mode (Scenario Outline)
  - Division by zero is an error
- [input-validation.feature](calculator-bdd/src/test/resources/features/input-validation.feature) — Input validation
  - Invalid keys do not change the focused bit (Scenario Outline)
- [modes-and-flags.feature](calculator-bdd/src/test/resources/features/modes-and-flags.feature) — Number modes and arithmetic flags
  - Toggling mode updates decimal equivalents (Scenario Outline)
  - Signed overflow updates result flags
  - Division by zero leaves an error without a result or trace
- [modulo.feature](calculator-bdd/src/test/resources/features/modulo.feature) — Binary modulo
  - Find the remainder in a selected mode (Scenario Outline)
  - Modulo by zero is an error
- [multiplication.feature](calculator-bdd/src/test/resources/features/multiplication.feature) — Binary multiplication
  - Multiply binary values in a selected mode (Scenario Outline)
- [settings.feature](calculator-bdd/src/test/resources/features/settings.feature) — Calculator settings
  - Settings toggles update their values (Scenario Outline)
  - Animation speed is shared with playback
  - Selecting a number mode updates decimal equivalents (Scenario Outline)
  - Playback sounds distinguish gates, carries, and the result
  - Arithmetic errors play an error sound
  - Muted settings suppress sound feedback
- [subtraction.feature](calculator-bdd/src/test/resources/features/subtraction.feature) — Binary subtraction
  - Subtract binary values in a selected mode (Scenario Outline)
- [ui-interaction.feature](calculator-bdd/src/test/resources/features/ui-interaction.feature) — Headless calculator interaction
  - Clicking a bit toggles its value (Scenario Outline)
  - Binary keys set the focused bit
  - Focused bits accept binary keys from the keyboard
  - Enter computes, Clear resets, and Copy uses the clipboard port
  - Playback supports controls and speed changes
  - Main display separates result, carry, and fractional cells (Scenario Outline)
- [visualization-trace.feature](calculator-bdd/src/test/resources/features/visualization-trace.feature) — Trace driven circuit visualization
  - Trace 5 + 3 through all full adders (Scenario Outline)
  - Computed operations open their matching circuit (Scenario Outline)
  - Playback advances signals and returns to the calculator
  - A zero divisor stays on the calculator screen
  - Enter starts a circuit and Escape returns to the calculator
<!-- END GENERATED SCENARIO LIST -->

## Diagrams

Each diagram has an editable Mermaid source (`.mmd`) and committed PNG and SVG exports.

### Product and architecture

| Diagram | Export | Source |
| --- | --- | --- |
| Use cases | [PNG](docs/diagrams/use-case.png) · [SVG](docs/diagrams/use-case.svg) | [Mermaid](docs/diagrams/use-case.mmd) |
| Core and UI classes | [PNG](docs/diagrams/class-diagram.png) · [SVG](docs/diagrams/class-diagram.svg) | [Mermaid](docs/diagrams/class-diagram.mmd) |
| Compute and playback sequence | [PNG](docs/diagrams/sequence-compute.png) · [SVG](docs/diagrams/sequence-compute.svg) | [Mermaid](docs/diagrams/sequence-compute.mmd) |
| Maven modules | [PNG](docs/diagrams/module-dependencies.png) · [SVG](docs/diagrams/module-dependencies.svg) | [Mermaid](docs/diagrams/module-dependencies.mmd) |
| BDD workflow | [PNG](docs/diagrams/bdd-workflow.png) · [SVG](docs/diagrams/bdd-workflow.svg) | [Mermaid](docs/diagrams/bdd-workflow.mmd) |

![Use-case diagram](docs/diagrams/use-case.svg)
![Module dependency diagram](docs/diagrams/module-dependencies.svg)

### Gate diagrams

| Diagram | Export | Source |
| --- | --- | --- |
| Full adder | [PNG](docs/diagrams/full-adder.png) · [SVG](docs/diagrams/full-adder.svg) | [Mermaid](docs/diagrams/full-adder.mmd) |
| Ripple-carry adder | [PNG](docs/diagrams/ripple-carry-adder.png) · [SVG](docs/diagrams/ripple-carry-adder.svg) | [Mermaid](docs/diagrams/ripple-carry-adder.mmd) |
| Array multiplier cell | [PNG](docs/diagrams/array-multiplier-cell.png) · [SVG](docs/diagrams/array-multiplier-cell.svg) | [Mermaid](docs/diagrams/array-multiplier-cell.mmd) |

![Full-adder gate diagram](docs/diagrams/full-adder.svg)
![Ripple-carry adder diagram](docs/diagrams/ripple-carry-adder.svg)
![Array multiplier cell diagram](docs/diagrams/array-multiplier-cell.svg)

## Roadmap

- **Future:** explore a web version while keeping the arithmetic engine UI-free.
- **Deferred:** add calculation history behind an interface; MySQL persistence remains out of
  scope for v1.
- **Release polish:** replace the demo GIF placeholder and add real screenshots.

## Release: v0.1.0

Prepare and tag a release from the updated, green `main` branch:

1. Update the parent version and each module's parent version from `0.1.0-SNAPSHOT` to `0.1.0`.
2. Run `mvnw.cmd clean verify`, then commit the release version update.
3. Create and push the annotated tag:

   ```bat
   git tag -a v0.1.0 -m "Release v0.1.0"
   git push origin main --tags
   ```

4. Build the Windows JAR with `mvnw.cmd -DskipTests package`; attach
   `calculator-ui\target\calculator-ui-0.1.0.jar` to the GitHub release if publishing one.
5. After the release, advance the project to `0.1.1-SNAPSHOT`.

## License

This project is licensed under the [MIT License](LICENSE).

## Author

Rayan ECS
