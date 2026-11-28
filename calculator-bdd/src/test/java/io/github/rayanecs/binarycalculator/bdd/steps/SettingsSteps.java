package io.github.rayanecs.binarycalculator.bdd.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.rayanecs.binarycalculator.core.alu.Mode;
import io.github.rayanecs.binarycalculator.ui.audio.SoundCue;
import io.github.rayanecs.binarycalculator.ui.audio.SoundEffectsController;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorSessionViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel.Operand;
import io.github.rayanecs.binarycalculator.ui.viewmodel.PlaybackViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.SettingsViewModel;
import java.util.ArrayList;
import java.util.List;

/** Drives theme, sound, and playback-speed settings without a scene graph. */
public class SettingsSteps {
    private SettingsViewModel settings;
    private PlaybackViewModel playback;
    private CalculatorViewModel calculator;
    private CalculatorSessionViewModel session;
    private List<SoundCue> soundCues;
    private SoundEffectsController soundEffects;

    @Given("the settings models are initialized")
    public void theSettingsModelsAreInitialized() {
        calculator = new CalculatorViewModel(text -> {});
        playback = new PlaybackViewModel();
        settings = new SettingsViewModel(calculator, playback);
        session = new CalculatorSessionViewModel(calculator, playback);
    }

    @When("I toggle the {string} preference")
    public void iToggleThePreference(String preference) {
        switch (preference) {
            case "theme" -> settings.toggleTheme();
            case "sound" -> settings.toggleSound();
            default -> throw new IllegalArgumentException("Unknown preference: " + preference);
        }
    }

    @Then("the {string} preference is {string}")
    public void thePreferenceIs(String preference, String expected) {
        String actual = switch (preference) {
            case "theme" -> settings.theme().name();
            case "sound" -> Boolean.toString(settings.soundEnabled());
            default -> throw new IllegalArgumentException("Unknown preference: " + preference);
        };
        assertEquals(expected, actual);
    }

    @When("I set animation speed to {double}")
    public void iSetAnimationSpeedTo(double speed) {
        settings.setAnimationSpeed(speed);
    }

    @Then("playback speed is {double}")
    public void playbackSpeedIs(double expected) {
        assertEquals(expected, playback.speed(), 0.0001);
    }

    @Given("settings input A is {string}")
    public void settingsInputAIs(String bits) {
        calculator.setInputBits(Operand.A, bits);
    }

    @When("I select mode {string} in settings")
    public void iSelectModeInSettings(String mode) {
        settings.setMode(Mode.valueOf(mode));
    }

    @Then("the selected settings mode is {string}")
    public void theSelectedSettingsModeIs(String expected) {
        assertEquals(expected, settings.mode().name());
    }

    @And("settings decimal A is {string}")
    public void settingsDecimalAIs(String expected) {
        assertEquals(expected, Integer.toString(calculator.decimalA()));
    }

    @Given("sound feedback is monitored")
    public void soundFeedbackIsMonitored() {
        theSettingsModelsAreInitialized();
        soundCues = new ArrayList<>();
        soundEffects = new SoundEffectsController(calculator, playback, settings, soundCues::add);
    }

    @And("sound operands A {string} and B {string} use {string}")
    public void soundOperandsUse(String a, String b, String operator) {
        calculator.setInputBits(Operand.A, a);
        calculator.setInputBits(Operand.B, b);
        calculator.setOperator(operator);
    }

    @When("I compute the sound operation")
    public void iComputeTheSoundOperation() {
        session.compute();
    }

    @When("I finish sound playback")
    public void iFinishSoundPlayback() {
        while (playback.isPlaying()) {
            playback.advance();
        }
    }

    @When("I mute sound feedback")
    public void iMuteSoundFeedback() {
        settings.setSoundEnabled(false);
    }

    @Then("sound feedback includes {string}")
    public void soundFeedbackIncludes(String cue) {
        assertTrue(soundCues.contains(SoundCue.valueOf(cue)),
                () -> "Observed sound cues at tick " + playback.currentTick() + ": " + soundCues);
    }

    @Then("sound feedback is empty")
    public void soundFeedbackIsEmpty() {
        assertTrue(soundCues.isEmpty());
    }
}
