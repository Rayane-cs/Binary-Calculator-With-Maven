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

/** Drives the core ALU through the binary subtraction scenarios. */
public class SubtractionSteps {
    private Mode mode;
    private BitWord a;
    private BitWord b;
    private AluResult result;

    @Given("the subtraction calculator is in {word} mode")
    public void theSubtractionCalculatorIsInMode(String modeName) {
        mode = Mode.valueOf(modeName.toUpperCase(Locale.ROOT));
    }

    @Given("subtraction A is {string}")
    public void subtractionAIs(String bits) {
        a = BitWord.fromBinary(bits);
    }

    @Given("subtraction B is {string}")
    public void subtractionBIs(String bits) {
        b = BitWord.fromBinary(bits);
    }

    @When("I compute subtraction")
    public void iComputeSubtraction() {
        result = Alu.execute(a, b, "-", mode);
    }

    @Then("the subtraction result is {string}")
    public void theSubtractionResultIs(String expectedBits) {
        assertEquals(expectedBits, result.result().toBinaryString());
    }

    @Then("flag C means no borrow and is {int}")
    public void flagCMeansNoBorrowAndIs(int expected) {
        assertEquals(expected == 1, result.flags().carry());
    }

    @Then("subtraction flag V is {int}")
    public void subtractionFlagVIs(int expected) {
        assertEquals(expected == 1, result.flags().overflow());
    }

    @Then("subtraction flag Z is {int}")
    public void subtractionFlagZIs(int expected) {
        assertEquals(expected == 1, result.flags().zero());
    }

    @Then("subtraction flag N is {int}")
    public void subtractionFlagNIs(int expected) {
        assertEquals(expected == 1, result.flags().negative());
    }

    @Then("the trace contains INVERT followed by ADD phases")
    public void theTraceContainsInvertFollowedByAddPhases() {
        List<NarrationEntry> entries = result.trace().narrationEntries();
        int invertTick = entries.stream()
                .filter(entry -> entry.phase() == NarrationEntry.Phase.INVERT)
                .mapToInt(NarrationEntry::tick)
                .min()
                .orElseThrow();
        int addTick = entries.stream()
                .filter(entry -> entry.phase() == NarrationEntry.Phase.ADD)
                .mapToInt(NarrationEntry::tick)
                .min()
                .orElseThrow();
        assertTrue(invertTick < addTick);
    }

    @Then("the inverted operand uses NOT gate events")
    public void theInvertedOperandUsesNotGateEvents() {
        long notGates = result.trace().ticks().stream()
                .flatMap(tick -> tick.events().stream())
                .filter(event -> event.gateType() == TraceEvent.GateType.NOT)
                .count();
        assertEquals(BitWord.WIDTH, notGates);
    }
}
