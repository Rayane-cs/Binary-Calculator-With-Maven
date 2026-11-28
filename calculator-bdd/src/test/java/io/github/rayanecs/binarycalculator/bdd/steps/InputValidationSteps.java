package io.github.rayanecs.binarycalculator.bdd.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel.Operand;

/** Checks that only binary keys can change a focused bit. */
public class InputValidationSteps {
    private CalculatorViewModel calculator;

    @Given("the input validation model is initialized")
    public void theInputValidationModelIsInitialized() {
        calculator = new CalculatorViewModel(text -> {});
    }

    @When("I click bit {int} of A for validation")
    public void iClickBitOfAForValidation(int bit) {
        calculator.clickBit(Operand.A, bit);
    }

    @When("I type input key {string}")
    public void iTypeInputKey(String key) {
        calculator.pressKey(key);
    }

    @Then("the validated A input is {string}")
    public void theValidatedAInputIs(String expected) {
        assertEquals(expected, calculator.aBits());
    }
}
