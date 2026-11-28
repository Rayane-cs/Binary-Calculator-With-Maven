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

  Scenario Outline: Selecting a number mode updates decimal equivalents
    Given the settings models are initialized
    And settings input A is "1111111111111111"
    When I select mode "<mode>" in settings
    Then the selected settings mode is "<mode>"
    And settings decimal A is "<decimal>"

    Examples:
      | mode     | decimal |
      | SIGNED   | -1      |
      | UNSIGNED | 65535   |

  Scenario: Playback sounds distinguish gates, carries, and the result
    Given sound feedback is monitored
    And sound operands A "1" and B "1" use "+"
    When I compute the sound operation
    And I finish sound playback
    Then sound feedback includes "GATE_TICK"
    And sound feedback includes "CARRY"
    And sound feedback includes "RESULT"

  Scenario: Arithmetic errors play an error sound
    Given sound feedback is monitored
    And sound operands A "1" and B "" use "/"
    When I compute the sound operation
    Then sound feedback includes "ERROR"

  Scenario: Muted settings suppress sound feedback
    Given sound feedback is monitored
    And sound operands A "1" and B "1" use "+"
    When I mute sound feedback
    And I compute the sound operation
    And I finish sound playback
    Then sound feedback is empty
