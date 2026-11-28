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

/** Drives the core ALU through the binary modulo scenarios. */
public class ModuloSteps {
    private Mode mode;
    private BitWord dividend;
    private BitWord divisor;
    private AluResult result;
    private RuntimeException error;

    @Given("the modulo unit is in {word} mode")
    public void theModuloUnitIsInMode(String modeName) {
        mode = Mode.valueOf(modeName.toUpperCase(Locale.ROOT));
    }

    @Given("the modulo dividend is {string}")
    public void theModuloDividendIs(String bits) {
        dividend = BitWord.fromBinary(bits);
    }

    @Given("the modulo divisor is {string}")
    public void theModuloDivisorIs(String bits) {
        divisor = BitWord.fromBinary(bits);
    }

    @When("I calculate the remainder")
    public void iCalculateTheRemainder() {
        try {
            result = Alu.execute(dividend, divisor, "%", mode);
        } catch (RuntimeException exception) {
            error = exception;
        }
    }

    @Then("the modulo result is {string}")
    public void theModuloResultIs(String expected) {
        assertNotNull(result, () -> String.valueOf(error));
        assertEquals(expected, result.result().toBinaryString());
    }

    @Then("the modulo trace is a short DIVIDE summary")
    public void theModuloTraceIsAShortDivideSummary() {
        assertNotNull(result, () -> String.valueOf(error));
        assertTrue(result.trace().narrationEntries().stream()
                .anyMatch(entry -> entry.phase() == NarrationEntry.Phase.DIVIDE));
        assertTrue(result.trace().ticks().stream()
                .flatMap(tick -> tick.events().stream())
                .allMatch(event -> event.gateType() == TraceEvent.GateType.INPUT));
    }

    @Then("modulo fails with {string}")
    public void moduloFailsWith(String expected) {
        assertNull(result);
        assertNotNull(error);
        assertEquals(expected, error.getMessage());
    }
}
