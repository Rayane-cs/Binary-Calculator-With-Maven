package io.github.rayanecs.binarycalculator.bdd.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.rayanecs.binarycalculator.core.alu.Alu;
import io.github.rayanecs.binarycalculator.core.alu.AluResult;
import io.github.rayanecs.binarycalculator.core.alu.BitWord;
import io.github.rayanecs.binarycalculator.core.alu.Mode;
import io.github.rayanecs.binarycalculator.core.trace.NarrationEntry;
import io.github.rayanecs.binarycalculator.core.trace.Trace;
import io.github.rayanecs.binarycalculator.core.trace.TraceEvent;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorSessionViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.PlaybackViewModel;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Asserts the deterministic trace emitted by binary addition. */
public class VisualizationTraceSteps {
    private BitWord a;
    private BitWord b;
    private AluResult result;
    private CalculatorViewModel sessionCalculator;
    private PlaybackViewModel sessionPlayback;
    private CalculatorSessionViewModel session;

    @Given("trace input A is {string}")
    public void traceInputAIs(String bits) {
        a = BitWord.fromBinary(bits);
    }

    @Given("trace input B is {string}")
    public void traceInputBIs(String bits) {
        b = BitWord.fromBinary(bits);
    }

    @When("I execute traced addition")
    public void iExecuteTracedAddition() {
        result = Alu.execute(a, b, "+", Mode.UNSIGNED);
    }

    @Then("the traced result is {string}")
    public void theTracedResultIs(String expected) {
        assertEquals(expected, result.result().toBinaryString());
    }

    @Then("the trace contains events for all {int} full adders")
    public void theTraceContainsEventsForAllFullAdders(int expectedCount) {
        Set<String> adderIds = events()
                .map(TraceEvent::id)
                .filter(id -> id.startsWith("fa["))
                .map(id -> id.substring(0, id.indexOf(']') + 1))
                .collect(java.util.stream.Collectors.toSet());
        Set<String> expectedIds = IntStream.range(0, expectedCount)
                .mapToObj(position -> "fa[" + position + "]")
                .collect(java.util.stream.Collectors.toSet());
        assertEquals(expectedIds, adderIds);
    }

    @Then("all input events are in tick 0")
    public void allInputEventsAreInTickZero() {
        var inputTick = trace().ticks().stream()
                .filter(tick -> tick.tick() == 0)
                .findFirst()
                .orElseThrow();
        assertEquals(33, inputTick.events().size());
        assertEquals(33, events().filter(event -> event.gateType() == TraceEvent.GateType.INPUT).count());
        assertTrue(inputTick.events().stream().allMatch(event -> event.gateType() == TraceEvent.GateType.INPUT));
    }

    @Then("carry events happen at increasing ticks")
    public void carryEventsHappenAtIncreasingTicks() {
        var carryEvents = events().filter(event -> event.id().endsWith(".carry-or")).toList();
        assertEquals(BitWord.WIDTH, carryEvents.size());
        for (int index = 0; index < carryEvents.size(); index++) {
            TraceEvent event = carryEvents.get(index);
            assertEquals("carry[" + (index + 1) + "]", event.outputWireId());
            assertEquals(index + 1, event.tick());
        }
    }

    @Then("the last narration phase is RESULT")
    public void theLastNarrationPhaseIsResult() {
        var entries = trace().narrationEntries();
        assertEquals(NarrationEntry.Phase.RESULT, entries.get(entries.size() - 1).phase());
    }

    @Then("the trace is deterministic")
    public void theTraceIsDeterministic() {
        assertEquals(trace(), Alu.execute(a, b, "+", Mode.UNSIGNED).trace());
    }

    @Then("the narration includes {string}")
    public void theNarrationIncludes(String expected) {
        assertTrue(trace().narrationEntries().stream().anyMatch(entry -> entry.text().equals(expected)));
    }

    @Given("a circuit playback session is initialized")
    public void aCircuitPlaybackSessionIsInitialized() {
        sessionCalculator = new CalculatorViewModel(text -> {});
        sessionPlayback = new PlaybackViewModel();
        session = new CalculatorSessionViewModel(sessionCalculator, sessionPlayback);
    }

    @Given("the circuit session input A is {string}")
    public void theCircuitSessionInputAIs(String bits) {
        sessionCalculator.setInputBits(CalculatorViewModel.Operand.A, bits);
    }

    @Given("the circuit session input B is {string}")
    public void theCircuitSessionInputBIs(String bits) {
        sessionCalculator.setInputBits(CalculatorViewModel.Operand.B, bits);
    }

    @Given("the circuit session operator is {string}")
    public void theCircuitSessionOperatorIs(String operator) {
        sessionCalculator.setOperator(operator);
    }

    @When("I compute from the calculator screen")
    public void iComputeFromTheCalculatorScreen() {
        session.compute();
    }

    @When("I press the session key {string}")
    public void iPressTheSessionKey(String key) {
        session.handleKey(key);
    }

    @Then("the active calculator screen is {string}")
    public void theActiveCalculatorScreenIs(String expected) {
        assertEquals(CalculatorSessionViewModel.Screen.valueOf(expected), session.screen());
    }

    @Then("playback is playing at tick {int}")
    public void playbackIsPlayingAtTick(int tick) {
        assertTrue(sessionPlayback.isPlaying());
        assertEquals(tick, sessionPlayback.currentTick());
    }

    @Then("the trace renders the {string} schematic")
    public void theTraceRendersTheSchematic(String layout) {
        Trace activeTrace = sessionCalculator.trace().orElseThrow();
        List<TraceEvent> activeEvents = activeTrace.ticks().stream()
                .flatMap(tick -> tick.events().stream())
                .toList();
        long fullAdderColumns = activeEvents.stream()
                .map(TraceEvent::id)
                .filter(id -> id.startsWith("fa["))
                .map(id -> id.substring(0, id.indexOf(']') + 1))
                .distinct()
                .count();
        switch (layout) {
            case "RIPPLE" -> {
                assertEquals(16, fullAdderColumns);
                assertTrue(hasPhase(activeTrace, NarrationEntry.Phase.ADD));
            }
            case "SUBTRACTOR" -> {
                assertEquals(16, fullAdderColumns);
                assertEquals(16, activeEvents.stream()
                        .filter(event -> event.gateType() == TraceEvent.GateType.NOT)
                        .count());
                assertTrue(hasPhase(activeTrace, NarrationEntry.Phase.INVERT));
            }
            case "MULTIPLIER" -> {
                assertEquals(256, activeEvents.stream()
                        .filter(event -> event.id().startsWith("partial-product["))
                        .filter(event -> event.gateType() == TraceEvent.GateType.AND)
                        .count());
                assertTrue(hasPhase(activeTrace, NarrationEntry.Phase.PARTIAL_PRODUCTS));
                assertTrue(hasPhase(activeTrace, NarrationEntry.Phase.SUM_ROWS));
            }
            case "DIVIDER" -> {
                assertEquals(32, activeEvents.stream()
                        .filter(event -> event.gateType() == TraceEvent.GateType.INPUT)
                        .count());
                assertTrue(hasPhase(activeTrace, NarrationEntry.Phase.DIVIDE));
                assertTrue(activeTrace.ticks().stream().mapToInt(tick -> tick.tick()).max().orElse(0) <= 2);
            }
            default -> throw new IllegalArgumentException("Unknown circuit layout: " + layout);
        }
    }

    @Then("the current wire {string} is {string}")
    public void theCurrentWireIs(String wireId, String expected) {
        assertEquals(expected.equals("1"), sessionPlayback.wireValuesAtCurrentTick().get(wireId));
    }

    @When("I advance the circuit clock")
    public void iAdvanceTheCircuitClock() {
        sessionPlayback.advance();
    }

    @Then("playback is at tick {int} and playing")
    public void playbackIsAtTickAndPlaying(int tick) {
        playbackIsPlayingAtTick(tick);
    }

    @Then("the current narration phase is {string}")
    public void theCurrentNarrationPhaseIs(String phase) {
        assertEquals(
                NarrationEntry.Phase.valueOf(phase),
                sessionPlayback.currentNarration().orElseThrow().phase());
    }

    @When("I return to the calculator")
    public void iReturnToTheCalculator() {
        session.backToCalculator();
    }

    @Then("the circuit playback is paused")
    public void playbackIsPaused() {
        assertFalse(sessionPlayback.isPlaying());
    }

    @Then("the circuit session error is {string}")
    public void theCircuitSessionErrorIs(String expected) {
        assertEquals(expected, sessionCalculator.errorMessage());
    }

    @Then("no circuit trace is loaded")
    public void noCircuitTraceIsLoaded() {
        assertTrue(sessionPlayback.trace().isEmpty());
    }

    private boolean hasPhase(Trace trace, NarrationEntry.Phase phase) {
        return trace.narrationEntries().stream().anyMatch(entry -> entry.phase() == phase);
    }

    private Trace trace() {
        return result.trace();
    }

    private Stream<TraceEvent> events() {
        return trace().ticks().stream().flatMap(tick -> tick.events().stream());
    }
}
