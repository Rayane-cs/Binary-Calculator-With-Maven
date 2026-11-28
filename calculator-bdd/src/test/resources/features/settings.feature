Feature: Calculator settings
  As a calculator user
  I want to change display and sound settings
  So that the calculator matches my preferences

  Scenario Outline: Settings toggles update their values
    Given the settings models are initialized
    When I toggle the "<setting>" preference
    Then the "<setting>" preference is "<value>"

    Examples:
      | setting | value |
      | theme   | DARK  |
      | sound   | false |

  Scenario: Animation speed is shared with playback
    Given the settings models are initialized
    When I set animation speed to 2.5
    Then playback speed is 2.5
