# Binary Calculator With Maven: Specification

Status: v1 specification, built from the author's answers. Items marked **(assumption)** were
not stated explicitly and should be confirmed before or during implementation.

## 1. Vision

A calculator that does not just give an answer: it **shows the machine thinking**. The user
enters two 16-bit binary numbers stacked like a pen-and-paper operation, picks an operator,
and the app replaces the calculator view with an animated logic-gate circuit that computes the
result in front of them. It must look professional and creative, and it must be correct.

Primary audiences: the Génie Logiciel teacher (grading), classmates, GitHub visitors.

## 2. Scope

| In v1 | Out of v1 |
|---|---|
| JavaFX desktop app, Windows | Web version (future project) |
| `+ − × ÷ %` on 16-bit numbers | Chained operations, hex/octal, other operators |
| Signed (default) and unsigned modes | MySQL database / history (deferred) |
| Gate-level animation for `+ − ×` | Long-division animation |
| Cucumber BDD, multi-module Maven | Registers diagram of a full CPU |
| Sound, themes, settings panel | Slow/instant teaching modes, step counter |

## 3. Number semantics

- Word = 16 bits, bit 15 = MSB. Two's complement for signed mode.
- Ranges: signed −32768 … 32767; unsigned 0 … 65535.
- Empty input = 0. Input is always 16 cells; fewer typed bits are padded with zeros on the left.
- Result display: leading zeros trimmed (`0` is shown as `0`). Binary only.
- A decimal equivalent is shown beside each number on the main view only.

### Flags (all operations)
| Flag | Meaning |
|---|---|
| C | Carry out of the MSB (for subtraction: `1` means no borrow) |
| V | Overflow: signed mode = result outside −32768…32767; unsigned mode = result outside 0…65535 |
| Z | Result (16 bits) is zero |
| N | MSB of the result (meaningful in signed mode, shown inactive in unsigned mode) |

### Operation rules

| Op | Method | Result display |
|---|---|---|
| `+` | 16 full adders chained, carry-in 0 | 16 bits **plus an extra carry cell** on the left |
| `−` | `A + NOT(B) + 1` through the same adder | 16 bits; negative wraps in two's complement |
| `×` | Hardware array multiplier (16×16 AND matrix + adder rows) | Low 16 bits; **V flag** if the full 32-bit product does not fit |
| `÷` | Shift-and-subtract divider built on the subtractor | Quotient (integer bits) `.` 2 fractional bits (truncated), plus remainder row |
| `%` | Remainder from the same divider | 16 bits; sign follows the dividend |

- `÷` and `%` by zero → error state: message, red highlight, no result, no animation.
- Signed multiplication: use a sign-magnitude wrapper or Baugh-Wooley, whichever yields the
  clearest animation. Record the choice in `docs/adr/`. **(assumption)**
- Signed division with a negative result: the truncated fixed-point value (16 integer bits +
  2 fractional bits) is shown as the two's complement of the magnitude. Truncation is toward
  zero, so `−11.8` becomes `−11.75`. **(assumption, settle it while writing the scenarios)**
- `−32768 ÷ −1` does not fit in 16 signed bits: set V.

### Reference examples (from the assignment, must be in the feature files)

| A | op | B | Result |
|---|---|---|---|
| 111011 | + | 101111 | 1101010 |
| 111011 | − | 101111 | 1100 |
| 111011 | × | 101111 | 101011010101 |
| 111011 | ÷ | 101 | 1011.11 (remainder 100) |
| 111011 | % | 101 | 100 |
| 01010 | + | 11101 | 100111 |

Edge cases to cover: `1111111111111111 + 1` in both modes, `0111111111111111 + 1` (signed
overflow), `1 − 10` (negative wrap), `0100000000000000 × 10` (multiply overflow), `x ÷ 0`,
`x % 0`, `−32768 ÷ −1`, all-zero inputs, empty inputs.

## 4. Engine architecture (`calculator-core`)

```
BitWord (16 bits)  ──►  Alu.execute(a, b, op, mode)  ──►  AluResult
                                   │                         ├─ result bits (+ carry cell / fraction cells)
                                   │                         ├─ remainder (÷, %)
                                   │                         ├─ Flags (C V Z N)
                                   └──► Trace                └─ error (if any)
```

- `Gate` primitives: AND, OR, XOR, NOT. `HalfAdder`, `FullAdder`, `RippleCarryAdder`,
  `ArrayMultiplier`, `Divider`.
- Every gate evaluation emits a `TraceEvent`: `id`, `gateType`, `inputWireIds`, `outputWireId`,
  `value`, `tick`.
- **Tick** = a set of events that happen "at the same time". Inputs of all 16 columns light up
  in tick 0 (parallel). The carry then propagates column by column as later ticks, so
  propagation is visible and the speed slider controls it. **(assumption: confirms how
  "all in parallel" and "chained full adders" fit together)**
- `Trace` also holds narration entries: `{tick, phase, text}`. Phases: `LOAD`, `INVERT`,
  `ADD`, `PARTIAL_PRODUCTS`, `SUM_ROWS`, `DIVIDE`, `RESULT`, `ERROR`.
- Pure functions, immutable results, deterministic. No JavaFX, no I/O.
- Division/modulo produce a short summary trace (divider block, a few narration entries). No
  long-division animation in v1. **(assumption)**

## 5. UI architecture (`calculator-ui`)

MVVM. View-models are plain Java (JavaFX `javafx.beans` properties allowed, no scene graph):

- `CalculatorViewModel`: A bits, B bits, operator, mode, result, flags, error, `compute()`,
  `clear()`, `copyResult()`.
- `PlaybackViewModel`: loaded `Trace`, current tick, playing, speed; `play()`, `pause()`,
  `stepForward()`, `stepBack()`, `restart()`.
- `SettingsViewModel`: animation speed, theme (light/dark), signed/unsigned, sound on/off.

Views (JavaFX): `CalculatorView` (vertical operation), `CircuitView` (gate animation),
`NarrationPanel`, `FlagsBar`, `SettingsPanel`. The circuit is drawn on a scalable canvas or
scene group so it **always fits** the window.

### Main view (idle)

```
┌─────────────────────────────────────────────────────────────────┐
│ Binary Calculator                      Signed ▾   ⚙   🔊        │
├─────────────────────────────────────────────────────────────────┤
│   bit: 15 …………………………………………………… 0                                   │
│  [ + ]    A   [0][0][0][0] [0][0][0][0] [0][0][0][0] [0][0][0][0]   = 0 │
│  [ − ]    B   [0][0][0][0] [0][0][0][0] [0][0][1][0] [1][0][1][0]   = 10│
│  [ × ]   ─────────────────────────────────────────────          │
│  [ ÷ ]    =   [C][ … result cells … ]                          = …  │
│  [ % ]    flags:  C  V  Z  N                                    │
│                                                                 │
│           [ Clear ]  [ Copy ]            [ Compute  ⏎ ]         │
└─────────────────────────────────────────────────────────────────┘
```

- Operator buttons: five symbol buttons in a column on the **left**; the selected operator
  sits at the left of B with a line under B, as on paper. The result sits under the line.
- Each bit is its own box; click toggles 0/1. Bit position labels above. Groups of 4.
- Window: resizable; default large desktop size; minimum size defined so nothing overlaps.

### Running view

On Compute, the main view is **replaced** by the circuit view: schematic gates and adders,
lit wires, flag lights, narration panel, and a playback bar (play/pause, step back/forward,
restart, speed slider). A "Back to calculator" button returns to the main view with the result
filled in.

### Style

Mix of neon circuit glow (gate view) and clean educational layout (main view), with a
light/dark theme toggle in settings. Colors: inputs, carry, result, error each distinct and
also labelled. Sound effects (on/off in settings). No copyrighted assets.

Style reference: the author's TikTok inspiration video. Drop 2 or 3 screenshots into
`docs/reference/` and attach them to the Codex prompt for the visual tasks.

## 6. BDD plan (`calculator-bdd`)

```
src/test/resources/features/
  addition.feature          subtraction.feature      multiplication.feature
  division.feature          modulo.feature           input-validation.feature
  modes-and-flags.feature   visualization-trace.feature
  ui-interaction.feature    settings.feature
src/test/java/.../steps/    one step-definition class per feature area
src/test/java/.../oracle/   randomized comparison against Java arithmetic
```

Sample scenario style:

```gherkin
Feature: Binary addition
  As a student
  I want to add two 16-bit binary numbers
  So that I can see how a computer adds with full adders

  Scenario Outline: Add two numbers
    Given the calculator is in <mode> mode
    And A is "<a>"
    And B is "<b>"
    When I compute "+"
    Then the result is "<result>"
    And the carry cell is <carry>

    Examples:
      | mode     | a      | b      | result  | carry |
      | unsigned | 111011 | 101111 | 1101010 | 0     |
```

UI scenarios drive the view-models: "When I click bit 3 of A", "When I press Enter",
"Then the playback is at tick 0", "When I set the speed to fast".

## 7. Documentation deliverables (graded + showcase)

Sources in `docs/diagrams/` (PlantUML or Mermaid) with exported PNG/SVG committed so they
render on GitHub:

1. Use-case diagram (user, compute, change mode, control playback, adjust settings)
2. Class diagram (`core` and `ui` modules)
3. Sequence diagram (press Enter → ALU → Trace → playback)
4. Module/component diagram (Maven modules and dependencies)
5. Activity diagram of the BDD workflow (red → green → refactor)
6. Gate diagrams: full adder, ripple-carry adder, array multiplier cell

Confirm with the teacher which diagrams the module requires and adapt this list.

README sections: title + badges (CI, license), demo GIF, features, how it works, screenshots,
tech stack, getting started (prerequisites, `run.cmd`, build the JAR, run tests), project
structure, scenario list (living documentation), diagrams, roadmap (web version, MySQL
history), license, author. Mirror the layout of the `bibliotheque` README.

## 8. Delivery

- Run: `run.cmd` (one command). Package: runnable JAR through the Maven Shade plugin and a
  separate `Launcher` main class (plain class that calls `Application.launch`). The JAR is
  Windows-specific because of JavaFX native libraries; say so in the README.
- GitHub: public repo `Binary Calculator With Maven`, MIT license, `main` + `feature/*`
  branches, tags per release, GitHub Actions CI, Cucumber report uploaded as artifact.

## 9. Open points to confirm

1. "Keep it symbols": the engine is built from gates so the animation is truthful, while the
   interface keeps the symbol buttons `+ − × ÷ %`. Confirm this is what was meant.
2. Parallel vs ripple carry (see §4).
3. Division/modulo get a short animation only.
4. Which diagrams the teacher requires.
5. Signed division display for negative results (see §3).
