package io.github.rayanecs.binarycalculator.bdd.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.rayanecs.binarycalculator.core.alu.Alu;
import io.github.rayanecs.binarycalculator.core.alu.AluResult;
import io.github.rayanecs.binarycalculator.core.alu.BitWord;
import io.github.rayanecs.binarycalculator.core.alu.Mode;
import java.util.Locale;

/** Drives the core ALU through the binary addition scenarios. */
public class AdditionSteps {
    private Mode mode;
    private BitWord a;
    private BitWord b;
    private AluResult result;

    @Given("the calculator is in {word} mode")
    public void theCalculatorIsInMode(String modeName) {
        mode = Mode.valueOf(modeName.toUpperCase(Locale.ROOT));
    }

    @Given("A is {string}")
    public void aIs(String bits) {
        a = BitWord.fromBinary(bits);
    }

    @Given("B is {string}")
    public void bIs(String bits) {
        b = BitWord.fromBinary(bits);
    }

    @When("I compute {string}")
    public void iCompute(String operator) {
        result = Alu.execute(a, b, operator, mode);
    }

    @Then("the result is {string}")
    public void theResultIs(String expectedBits) {
        assertEquals(expectedBits, result.result().toBinaryString());
    }

    @Then("the carry cell is {int}")
    public void theCarryCellIs(int expectedCarry) {
        assertEquals(expectedCarry == 1, result.carryCell());
    }

    @Then("flag C is {int}")
    public void flagCarryIs(int expectedCarry) {
        assertEquals(expectedCarry == 1, result.flags().carry());
    }

    @Then("flag V is {int}")
    public void flagOverflowIs(int expectedOverflow) {
        assertEquals(expectedOverflow == 1, result.flags().overflow());
    }

    @Then("flag Z is {int}")
    public void flagZeroIs(int expectedZero) {
        assertEquals(expectedZero == 1, result.flags().zero());
    }

    @Then("flag N is {int}")
    public void flagNegativeIs(int expectedNegative) {
        assertEquals(expectedNegative == 1, result.flags().negative());
    }
}
