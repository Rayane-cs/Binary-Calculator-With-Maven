package io.github.rayanecs.binarycalculator.bdd.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.github.rayanecs.binarycalculator.ui.viewmodel.CalculatorViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.PlaybackViewModel;
import io.github.rayanecs.binarycalculator.ui.viewmodel.SettingsViewModel;

/** Drives theme, sound, and playback-speed settings without a scene graph. */
public class SettingsSteps {
    private SettingsViewModel settings;
    private PlaybackViewModel playback;

    @Given("the settings models are initialized")
    public void theSettingsModelsAreInitialized() {
        CalculatorViewModel calculator = new CalculatorViewModel(text -> {});
        playback = new PlaybackViewModel();
        settings = new SettingsViewModel(calculator, playback);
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
}
