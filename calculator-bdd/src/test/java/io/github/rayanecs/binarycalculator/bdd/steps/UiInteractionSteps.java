package io.github.rayanecs.binarycalculator.bdd.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.rayanecs.binarycalculator.core.trace.Trace;
import io.github.rayanecs.binarycalculator.core.trace.TraceTick;
import io.github.rayanecs.binarycalculator.core.alu.Mode;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel.Operand;
import io.github.rayanecs.binarycalculator.ui.viewmodel.PlaybackViewModel;
import java.util.List;
import java.util.Locale;

/** Drives calculator and playback view-models through interaction scenarios. */
public class UiInteractionSteps {
    private CalculatorViewModel calculator;
    private PlaybackViewModel playback;
    private String clipboardText;

    @Given("the calculator interaction model is initialized")
    public void theCalculatorInteractionModelIsInitialized() {
        clipboardText = null;
        calculator = new CalculatorViewModel(text -> clipboardText = text);
    }

    @When("I click bit {int} of {word}")
    public void iClickBitOfOperand(int bit, String operand) {
        calculator.clickBit(Operand.valueOf(operand.toUpperCase(Locale.ROOT)), bit);
    }

    @When("I focus bit {int} of {word}")
    public void iFocusBitOfOperand(int bit, String operand) {
        calculator.focusBit(Operand.valueOf(operand.toUpperCase(Locale.ROOT)), bit);
    }

    @Then("the {word} input is {string}")
    public void theOperandInputIs(String operand, String expected) {
        assertEquals(expected, input(operand));
    }

    @When("I press calculator key {string}")
    public void iPressCalculatorKey(String key) {
        calculator.pressKey(key);
    }

    @Given("the interaction inputs are A {string} and B {string}")
    public void theInteractionInputsAre(String a, String b) {
        calculator.setInputBits(Operand.A, a);
        calculator.setInputBits(Operand.B, b);
    }

    @Given("the interaction operator is {string}")
    public void theInteractionOperatorIs(String operator) {
        calculator.setOperator(operator);
    }

    @Given("the interaction mode is {string}")
    public void theInteractionModeIs(String mode) {
        calculator.setMode(Mode.valueOf(mode));
    }

    @Then("the result text is {string}")
    public void theResultTextIs(String expected) {
        assertEquals(expected, calculator.resultText());
    }

    @Then("the main display result bits are {string}")
    public void theMainDisplayResultBitsAre(String expected) {
        assertEquals(expected, calculator.resultBits());
    }

    @Then("the main display carry cell is {string}")
    public void theMainDisplayCarryCellIs(String expected) {
        assertEquals(expected, calculator.carryCellText());
    }

    @Then("the main display fractional cells are {string}")
    public void theMainDisplayFractionalCellsAre(String expected) {
        assertEquals(expected, calculator.fractionalBits());
    }

    @Then("the main display decimal equivalents are {string} and {string}")
    public void theMainDisplayDecimalEquivalentsAre(String decimalA, String decimalB) {
        assertEquals(decimalA, Integer.toString(calculator.decimalA()));
        assertEquals(decimalB, Integer.toString(calculator.decimalB()));
    }

    @When("I copy the result")
    public void iCopyTheResult() {
        calculator.copyResult();
    }

    @Then("the clipboard port contains {string}")
    public void theClipboardPortContains(String expected) {
        assertEquals(expected, clipboardText);
    }

    @When("I clear the calculator interaction")
    public void iClearTheCalculatorInteraction() {
        calculator.clear();
    }

    @Then("the calculator interaction is cleared")
    public void theCalculatorInteractionIsCleared() {
        assertEquals("0000000000000000", calculator.aBits());
        assertEquals("0000000000000000", calculator.bBits());
        assertNull(calculator.resultText());
        assertNull(calculator.errorMessage());
        assertTrue(calculator.trace().isEmpty());
    }

    @Given("a playback trace with ticks 0 through 2 is loaded")
    public void aPlaybackTraceWithTicksZeroThroughTwoIsLoaded() {
        playback = new PlaybackViewModel();
        playback.load(new Trace(
                List.of(
                        new TraceTick(0, List.of()),
                        new TraceTick(1, List.of()),
                        new TraceTick(2, List.of())),
                List.of()));
    }

    @When("I start playback")
    public void iStartPlayback() {
        playback.play();
    }

    @Then("playback is playing")
    public void playbackIsPlaying() {
        assertTrue(playback.isPlaying());
    }

    @When("I pause playback")
    public void iPausePlayback() {
        playback.pause();
    }

    @Then("playback is paused")
    public void playbackIsPaused() {
        assertFalse(playback.isPlaying());
    }

    @When("I step playback forward")
    public void iStepPlaybackForward() {
        playback.stepForward();
    }

    @When("I step playback backward")
    public void iStepPlaybackBackward() {
        playback.stepBack();
    }

    @Then("playback is at tick {int}")
    public void playbackIsAtTick(int expected) {
        assertEquals(expected, playback.currentTick());
    }

    @When("I set playback speed to {double}")
    public void iSetPlaybackSpeedTo(double speed) {
        playback.setSpeed(speed);
    }

    @Then("the playback rate is {double}")
    public void thePlaybackRateIs(double expected) {
        assertEquals(expected, playback.speed(), 0.0001);
    }

    @When("I restart playback")
    public void iRestartPlayback() {
        playback.restart();
    }

    @Then("playback is stopped at tick 0")
    public void playbackIsStoppedAtTickZero() {
        assertFalse(playback.isPlaying());
        assertEquals(0, playback.currentTick());
    }

    private String input(String operand) {
        return switch (operand.toUpperCase(Locale.ROOT)) {
            case "A" -> calculator.aBits();
            case "B" -> calculator.bBits();
            default -> throw new IllegalArgumentException("Unknown operand: " + operand);
        };
    }
}
