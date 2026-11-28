package io.github.rayanecs.binarycalculator.bdd.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.rayanecs.binarycalculator.core.alu.Mode;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel.Operand;
import java.util.Locale;

/** Checks mode-dependent decimal displays, ALU flags, and arithmetic errors. */
public class ModesAndFlagsSteps {
    private CalculatorViewModel calculator;

    @Given("a mode calculator is initialized in {word} mode")
    public void aModeCalculatorIsInitializedInMode(String modeName) {
        calculator = new CalculatorViewModel(text -> {});
        calculator.setMode(Mode.valueOf(modeName.toUpperCase(Locale.ROOT)));
    }

    @Given("mode input A is {string}")
    public void modeInputAIs(String bits) {
        calculator.setInputBits(Operand.A, bits);
    }

    @Given("mode input B is {string}")
    public void modeInputBIs(String bits) {
        calculator.setInputBits(Operand.B, bits);
    }

    @Then("decimal A is {int}")
    public void decimalAIs(int expected) {
        assertEquals(expected, calculator.decimalA());
    }

    @Then("decimal B is {int}")
    public void decimalBIs(int expected) {
        assertEquals(expected, calculator.decimalB());
    }

    @When("I toggle signed and unsigned mode")
    public void iToggleSignedAndUnsignedMode() {
        calculator.toggleMode();
    }

    @Then("calculator mode is {word}")
    public void calculatorModeIs(String expected) {
        assertEquals(Mode.valueOf(expected.toUpperCase(Locale.ROOT)), calculator.mode());
    }

    @Given("the mode operator is {string}")
    public void theModeOperatorIs(String operator) {
        calculator.setOperator(operator);
    }

    @When("I press Enter in the mode calculator")
    public void iPressEnterInTheModeCalculator() {
        calculator.pressKey("Enter");
    }

    @Then("the mode result is {string}")
    public void theModeResultIs(String expected) {
        assertEquals(expected, calculator.resultText());
    }

    @Then("the mode flag {word} is {word}")
    public void flagIs(String flag, String expected) {
        boolean value = switch (flag.toUpperCase(Locale.ROOT)) {
            case "C" -> calculator.flags().carry();
            case "V" -> calculator.flags().overflow();
            case "Z" -> calculator.flags().zero();
            case "N" -> calculator.flags().negative();
            default -> throw new IllegalArgumentException("Unknown flag: " + flag);
        };
        assertEquals(Boolean.parseBoolean(expected), value);
    }

    @Then("calculator error is {string}")
    public void calculatorErrorIs(String expected) {
        assertEquals(expected, calculator.errorMessage());
    }

    @Then("the mode calculator has no result or trace")
    public void theModeCalculatorHasNoResultOrTrace() {
        assertNull(calculator.resultText());
        assertTrue(calculator.trace().isEmpty());
        assertFalse(calculator.errorMessage().isEmpty());
    }
}
