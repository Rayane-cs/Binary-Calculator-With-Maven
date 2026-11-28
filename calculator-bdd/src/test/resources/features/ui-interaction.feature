Feature: Headless calculator interaction
  As a calculator user
  I want controls to update the view-model state
  So that the JavaFX view can remain a thin layer

  Scenario Outline: Clicking a bit toggles its value
    Given the calculator interaction model is initialized
    When I click bit <bit> of <operand>
    Then the <operand> input is "<expected>"

    Examples:
      | operand | bit | expected         |
      | A       | 0   | 0000000000000001 |
      | A       | 7   | 0000000010000000 |
      | B       | 3   | 0000000000001000 |

  Scenario: Binary keys set the focused bit
    Given the calculator interaction model is initialized
    When I click bit 3 of A
    And I press calculator key "0"
    And I press calculator key "1"
    And I press calculator key "1"
    Then the A input is "0000000000001000"

  Scenario: Focused bits accept binary keys from the keyboard
    Given the calculator interaction model is initialized
    When I focus bit 5 of A
    And I press calculator key "1"
    Then the A input is "0000000000100000"

  Scenario: Enter computes, Clear resets, and Copy uses the clipboard port
    Given the calculator interaction model is initialized
    And the interaction inputs are A "1010" and B "0101"
    And the interaction operator is "+"
    When I press calculator key "Enter"
    Then the result text is "1111"
    When I copy the result
    Then the clipboard port contains "1111"
    When I clear the calculator interaction
    Then the calculator interaction is cleared

  Scenario: Playback supports controls and speed changes
    Given a playback trace with ticks 0 through 2 is loaded
    When I start playback
    Then playback is playing
    When I pause playback
    Then playback is paused
    When I step playback forward
    Then playback is at tick 1
    When I step playback backward
    Then playback is at tick 0
    When I set playback speed to 2.5
    Then the playback rate is 2.5
    When I start playback
    And I restart playback
    Then playback is stopped at tick 0

  Scenario Outline: Main display separates result, carry, and fractional cells
    Given the calculator interaction model is initialized
    And the interaction inputs are A "<a>" and B "<b>"
    And the interaction mode is "<mode>"
    And the interaction operator is "<operator>"
    When I press calculator key "Enter"
    Then the main display result bits are "<bits>"
    And the main display carry cell is "<carry>"
    And the main display fractional cells are "<fraction>"
    And the main display decimal equivalents are "<decimalA>" and "<decimalB>"

    Examples:
      | a                | b                | mode     | operator | bits | carry | fraction | decimalA | decimalB |
      | 1111111111111111 | 0000000000000001 | UNSIGNED | +        | 0    | 1     |          | 65535    | 1        |
      | 111011           | 101              | SIGNED   | /        | 1011 |       | 11       | 59       | 5        |
