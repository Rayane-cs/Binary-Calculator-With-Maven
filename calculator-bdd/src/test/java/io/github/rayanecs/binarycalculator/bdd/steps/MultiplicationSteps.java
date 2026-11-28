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
import io.github.rayanecs.binarycalculator.core.trace.TraceEvent;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/** Drives the core ALU through the binary multiplication scenarios. */
public class MultiplicationSteps {
    private Mode mode;
    private BitWord a;
    private BitWord b;
    private AluResult result;

    @Given("the multiplier is in {word} mode")
    public void theMultiplierIsInMode(String modeName) {
        mode = Mode.valueOf(modeName.toUpperCase(Locale.ROOT));
    }

    @Given("multiplier A is {string}")
    public void multiplierAIs(String bits) {
        a = BitWord.fromBinary(bits);
    }

    @Given("multiplier B is {string}")
    public void multiplierBIs(String bits) {
        b = BitWord.fromBinary(bits);
    }

    @When("I multiply")
    public void iMultiply() {
        result = Alu.execute(a, b, "*", mode);
    }

    @Then("the low 16-bit result is {string}")
    public void theLowSixteenBitResultIs(String expected) {
        assertEquals(expected, result.result().toBinaryString());
    }

    @Then("multiplication flag V is {int}")
    public void multiplicationFlagVIs(int expected) {
        assertEquals(expected == 1, result.flags().overflow());
    }

    @Then("the trace contains PARTIAL_PRODUCTS followed by SUM_ROWS phases")
    public void theTraceContainsPartialProductsAndSumRowsPhases() {
        List<NarrationEntry> entries = result.trace().narrationEntries();
        int partialProducts = entries.stream()
                .filter(entry -> entry.phase() == NarrationEntry.Phase.PARTIAL_PRODUCTS)
                .mapToInt(NarrationEntry::tick)
                .min()
                .orElseThrow();
        int sumRows = entries.stream()
                .filter(entry -> entry.phase() == NarrationEntry.Phase.SUM_ROWS)
                .mapToInt(NarrationEntry::tick)
                .min()
                .orElseThrow();
        assertTrue(partialProducts <= sumRows);
    }

    @Then("the trace contains all 256 partial-product AND gates")
    public void theTraceContainsAllPartialProductAndGates() {
        long count = events()
                .filter(event -> event.gateType() == TraceEvent.GateType.AND)
                .filter(event -> event.id().startsWith("partial-product["))
                .count();
        assertEquals(256, count);
    }

    private Stream<TraceEvent> events() {
        return result.trace().ticks().stream().flatMap(tick -> tick.events().stream());
    }
}
