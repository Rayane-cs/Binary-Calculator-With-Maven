package io.github.rayanecs.binarycalculator.bdd.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import java.util.Locale;

/** Drives the core ALU through the binary division scenarios. */
public class DivisionSteps {
    private Mode mode;
    private BitWord dividend;
    private BitWord divisor;
    private AluResult result;
    private RuntimeException error;

    @Given("the divider is in {word} mode")
    public void theDividerIsInMode(String modeName) {
        mode = Mode.valueOf(modeName.toUpperCase(Locale.ROOT));
    }

    @Given("the dividend is {string}")
    public void theDividendIs(String bits) {
        dividend = BitWord.fromBinary(bits);
    }

    @Given("the divisor is {string}")
    public void theDivisorIs(String bits) {
        divisor = BitWord.fromBinary(bits);
    }

    @When("I divide")
    public void iDivide() {
        try {
            result = Alu.execute(dividend, divisor, "/", mode);
        } catch (RuntimeException exception) {
            error = exception;
        }
    }

    @Then("the division display is {string}")
    public void theDivisionDisplayIs(String expected) {
        assertNotNull(result, () -> String.valueOf(error));
        String summary = result.trace().narrationEntries().stream()
                .filter(entry -> "DIVIDE".equals(entry.phase().name()))
                .map(NarrationEntry::text)
                .findFirst()
                .orElse("");
        assertTrue(summary.contains(expected));
    }

    @Then("the division remainder is {string}")
    public void theDivisionRemainderIs(String expected) {
        assertNotNull(result, () -> String.valueOf(error));
        String summary = result.trace().narrationEntries().stream()
                .filter(entry -> "DIVIDE".equals(entry.phase().name()))
                .map(NarrationEntry::text)
                .findFirst()
                .orElse("");
        assertTrue(summary.contains("remainder " + expected));
    }

    @Then("the division flag V is {int}")
    public void theDivisionFlagVIs(int expected) {
        assertNotNull(result, () -> String.valueOf(error));
        assertEquals(expected == 1, result.flags().overflow());
    }

    @Then("the division trace is a short DIVIDE summary")
    public void theDivisionTraceIsAShortDivideSummary() {
        assertNotNull(result, () -> String.valueOf(error));
        assertTrue(result.trace().narrationEntries().stream()
                .anyMatch(entry -> "DIVIDE".equals(entry.phase().name())));
        assertTrue(result.trace().ticks().stream()
                .flatMap(tick -> tick.events().stream())
                .allMatch(event -> event.gateType() == TraceEvent.GateType.INPUT));
    }

    @Then("division fails with {string}")
    public void divisionFailsWith(String expected) {
        assertNull(result);
        assertNotNull(error);
        assertEquals(expected, error.getMessage());
    }
}
