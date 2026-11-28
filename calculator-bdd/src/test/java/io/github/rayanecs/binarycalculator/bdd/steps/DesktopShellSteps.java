package io.github.rayanecs.binarycalculator.bdd.steps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

/** Checks the public defaults used to create the JavaFX desktop window. */
public class DesktopShellSteps {
    private static final String APPLICATION_CLASS =
            "io.github.rayanecs.binarycalculator.ui.BinaryCalculatorApplication";

    private Class<?> applicationClass;

    @Given("the desktop shell is ready")
    public void theDesktopShellIsReady() {
        // The scenario inspects the application configuration without opening a native window.
    }

    @When("I inspect the default window settings")
    public void iInspectTheDefaultWindowSettings() throws ClassNotFoundException {
        applicationClass = Class.forName(APPLICATION_CLASS);
    }

    @Then("the window title is {string}")
    public void theWindowTitleIs(String expectedTitle) throws ReflectiveOperationException {
        assertEquals(expectedTitle, staticField("WINDOW_TITLE"));
    }

    @Then("the default window width is at least {int} pixels")
    public void theDefaultWindowWidthIsAtLeast(int minimumWidth) throws ReflectiveOperationException {
        assertTrue(((Number) staticField("INITIAL_WIDTH")).doubleValue() >= minimumWidth);
    }

    @Then("the default window height is at least {int} pixels")
    public void theDefaultWindowHeightIsAtLeast(int minimumHeight) throws ReflectiveOperationException {
        assertTrue(((Number) staticField("INITIAL_HEIGHT")).doubleValue() >= minimumHeight);
    }

    @Then("the window is resizable")
    public void theWindowIsResizable() throws ReflectiveOperationException {
        assertEquals(true, staticField("WINDOW_RESIZABLE"));
    }

    private Object staticField(String name) throws ReflectiveOperationException {
        return applicationClass.getField(name).get(null);
    }
}
