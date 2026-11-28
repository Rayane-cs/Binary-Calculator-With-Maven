package io.github.rayanecs.binarycalculator.bdd.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Asserts the deterministic trace emitted by binary addition. */
public class VisualizationTraceSteps {
    private BitWord a;
    private BitWord b;
    private AluResult result;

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

    private Trace trace() {
        return result.trace();
    }

    private Stream<TraceEvent> events() {
        return trace().ticks().stream().flatMap(tick -> tick.events().stream());
    }
}
