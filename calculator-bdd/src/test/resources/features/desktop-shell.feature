Feature: JavaFX desktop shell
  As a user
  I want an empty, resizable calculator window
  So that the desktop application has a clear starting point

  Scenario: The default window has the expected title and size
    Given the desktop shell is ready
    When I inspect the default window settings
    Then the window title is "Binary Calculator"
    And the default window width is at least 1000 pixels
    And the default window height is at least 700 pixels
    And the window is resizable
