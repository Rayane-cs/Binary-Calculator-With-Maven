# AGENTS.md

Guidance for AI coding agents (Codex) working in this repository.
**Read this file and `docs/SPEC.md` before every task.**

## 1. Project

**Binary Calculator With Maven** is a JavaFX desktop app that does 16-bit binary arithmetic
(`+ − × ÷ %`) and **shows how a computer really does it**: each operation is animated as
signals flowing through real logic gates.

- University project (Génie Logiciel module) **and** a public portfolio piece: quality, polish
  and documentation matter as much as working code.
- Solo developer. Windows. IntelliJ IDEA + Codex IDE extension.
- Priorities, in order: **correctness → visuals → tests → database** (database is deferred, see §9).

## 2. Golden rules

1. **BDD first.** For every behaviour: write or extend the `.feature` file → add step
   definitions → run the tests and watch them fail → commit → implement → watch them pass →
   refactor → commit. No production code without a scenario that demands it.
2. **Gates, not shortcuts.** The engine in `calculator-core` builds every result from gate
   primitives (AND, OR, XOR, NOT), half/full adders and shifts. Do **not** use Java's
   `+ - * / %` on operand values inside the engine (loop counters and array indexes are fine).
   The animation must show what really happened.
3. **Tests may cheat.** Tests may use `Integer.parseInt(s, 2)` and Java arithmetic as an
   independent oracle to verify the gate engine.
4. **The UI replays a trace.** The engine returns a `Trace` (ordered ticks of gate events).
   The UI only replays it. The UI never recomputes a result on its own.
5. **English everywhere:** code, comments, Gherkin, UI text, README, commit messages.
6. **Small steps.** One behaviour per commit. Conventional Commits:
   `test:`, `feat:`, `fix:`, `refactor:`, `docs:`, `chore:`, `ci:`.
7. **Stop and ask** if a rule here blocks you. Explain the conflict instead of working around it.

## 3. Tech stack

| Concern | Choice |
|---|---|
| Language | Java, **JDK 21 (LTS) or newer** (check `java -version` first) |
| Build | Maven, multi-module, **Maven Wrapper committed** (`mvnw`, `mvnw.cmd`) |
| UI | JavaFX (desktop). Web version is a *future* project, keep the core UI-free |
| BDD | Cucumber-JVM + JUnit 5 (JUnit Platform Suite) |
| Other tests | JUnit 5 (+ AssertJ allowed) |
| CI | GitHub Actions running `mvnw verify` |

**Versions:** use the latest *stable* releases from Maven Central at setup time (JavaFX,
Cucumber-JVM, JUnit 5, Maven plugins). Pin them once in the parent POM
(`<properties>` + `dependencyManagement`). No SNAPSHOT versions. Do not add dependencies that
are not needed. Explain each new dependency in the commit message.

## 4. Module layout

```
Binary Calculator With Maven/
├── pom.xml                  # parent POM (packaging pom, version management)
├── mvnw, mvnw.cmd, .mvn/
├── run.cmd                  # one-command launcher (Windows)
├── calculator-core/         # pure Java, NO JavaFX: gates, adders, ALU, trace, formatting
├── calculator-ui/           # JavaFX: view-models, views, circuit renderer, sound, themes
├── calculator-bdd/          # Cucumber features + step definitions (+ oracle tests)
├── docs/                    # SPEC.md, CODEX_PROMPTS.md, diagrams/, adr/, screenshots/
├── .github/workflows/ci.yml
├── LICENSE                  # MIT
└── README.md
```

Base package: `io.github.rayanecs.binarycalculator` (sub-packages per module:
`core.gate`, `core.alu`, `core.trace`, `core.format`, `ui.viewmodel`, `ui.view`,
`ui.circuit`, `ui.audio`, `ui.settings`).

Dependency direction: `calculator-bdd → calculator-ui → calculator-core`.
`calculator-core` must never depend on JavaFX. View-models must not touch the JavaFX scene
graph so they can be tested headlessly.

## 5. Behaviour digest (full detail in `docs/SPEC.md`)

- **Word size:** 16 bits. Signed (two's complement) by default; a toggle switches to unsigned.
- **Operations:** `+`, `−`, `×`, `÷`, `%`. One operation per run (no chaining).
- **Addition:** 16 chained full adders; an **extra carry cell** shows the carry-out.
- **Subtraction:** the computer way: `A + NOT(B) + 1` using the same adder. A negative result
  wraps in two's complement.
- **Multiplication:** hardware **array multiplier** (AND-gate matrix + adders). Display the low
  16 bits plus an **overflow flag** when the true product does not fit.
- **Division:** integer quotient, remainder, and **2 fractional bits, truncated**, shown in
  their own extra cells after a binary point. Example: `111011 ÷ 101 = 1011.11`, remainder `100`.
- **Modulo:** the remainder from the same divider. The sign follows the dividend.
- **Division/modulo by zero:** error state, no result.
- **Flags:** C (carry), V (overflow), Z (zero), N (negative).
- **Display:** binary only (no hex/octal). Result leading zeros trimmed. A decimal equivalent
  is shown beside each number on the main view (never inside the gate view).
- **Input:** click bit boxes to toggle; keys `0`/`1` also work; `Enter` computes.
  Empty input is treated as zero. Invalid characters are blocked while typing.

## 6. Visual rules

- Gate view uses **real schematic symbols** (AND, OR, XOR, NOT, full-adder blocks).
- Signals are animated: `1` lit, `0` dim. All 16 columns light up in parallel.
- Playback: autoplay with a **speed slider**, plus pause, step back/forward, rewind, restart.
- A narration panel explains each phase in plain English
  (example: `1 + 1 = 10 → write 0, carry 1`).
- Colors carry meaning (inputs, carries, results, errors). Never rely on color alone for flags:
  also use labels.
- Style: a mix of neon circuit glow and a clean educational layout; theme switchable
  (light/dark) in settings. The whole circuit **always fits** the window (scale to fit).
- Sound effects are on by default with a mute switch in settings. Synthesize sounds in code or
  use assets with a clear MIT/CC0 license. Never add assets of unknown license.
- Fonts: bold monospaced digits. Bundle only an open-licensed font (for example OFL) or fall
  back to the system monospaced font.

## 7. Testing rules

- English Gherkin (`Feature`, `Scenario`, `Scenario Outline`, `Given/When/Then`).
- Use `Scenario Outline` + `Examples` tables. The 4 examples from the assignment must be present.
- One `.feature` file per concern: `addition`, `subtraction`, `multiplication`, `division`,
  `modulo`, `input-validation`, `modes-and-flags`, `visualization-trace`, `ui-interaction`,
  `settings`.
- UI behaviour is tested through BDD by driving the **view-models** (click bit, press Enter,
  change mode, press play/pause) and asserting their state.
- Add a randomized oracle test (≥ 100 000 random pairs + all edge values) comparing the gate
  engine with Java arithmetic for every operation and both modes.
- Cucumber HTML/JSON reports are generated into `target/` and **not committed**. CI uploads the
  HTML report as a build artifact.

## 8. Git rules

- Branches: `main` is always green. Work on `feature/<topic>` branches and merge into `main`
  with `--no-ff` (or a pull request). Tag releases `v0.1.0`, `v0.2.0`, …
- Commit order must show the BDD cycle: `test:` (red) → `feat:` (green) → `refactor:`.
- Never commit: `target/`, IDE folders other than shared config, credentials, local `.env` files.

## 9. Out of scope for v1

- **No database in v1** (MySQL was cancelled for now). Keep the core clean so a history feature
  can be added later behind an interface. Do not add JDBC, MySQL or an ORM.
- No hex/octal, no chained operations, no web UI, no long-division animation.

## 10. Commands

```bat
mvnw.cmd clean verify                       :: build + all tests (run before every commit)
mvnw.cmd -pl calculator-bdd -am test        :: BDD tests only
run.cmd                                     :: build core, then launch the JavaFX app
mvnw.cmd -DskipTests package                :: build the runnable JAR (calculator-ui/target)
```

## 11. Definition of done (per task)

- [ ] A scenario existed first and was seen failing.
- [ ] `mvnw.cmd clean verify` passes.
- [ ] No Java arithmetic operators on operand values in `calculator-core`.
- [ ] No new warnings; code formatted consistently; public classes have short Javadoc.
- [ ] README / `docs/` updated if behaviour or commands changed.
- [ ] Conventional Commit messages; history shows red → green → refactor.
