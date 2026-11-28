Feature: Trace driven circuit visualization
  As a student
  I want an addition trace that shows the input signals and ripple carries
  So that I can follow the work of every full adder

  Scenario Outline: Trace 5 + 3 through all full adders
    Given trace input A is "<a>"
    And trace input B is "<b>"
    When I execute traced addition
    Then the traced result is "<result>"
    And the trace contains events for all 16 full adders
    And all input events are in tick 0
    And carry events happen at increasing ticks
    And the last narration phase is RESULT
    And the trace is deterministic
    And the narration includes "1 + 1 = 10 -> write 0, carry 1"

    Examples:
      | a   | b  | result |
      | 101 | 11 | 1000   |

  Scenario Outline: Computed operations open their matching circuit
    Given a circuit playback session is initialized
    And the circuit session input A is "<a>"
    And the circuit session input B is "<b>"
    And the circuit session operator is "<operator>"
    When I compute from the calculator screen
    Then the active calculator screen is "CIRCUIT"
    And playback is playing at tick 0
    And the trace renders the "<layout>" schematic

    Examples:
      | a      | b   | operator | layout      |
      | 101    | 11  | +        | RIPPLE      |
      | 101    | 11  | -        | SUBTRACTOR  |
      | 101    | 11  | *        | MULTIPLIER  |
      | 111011 | 101 | /        | DIVIDER     |
      | 111011 | 101 | %        | DIVIDER     |

  Scenario: Playback advances signals and returns to the calculator
    Given a circuit playback session is initialized
    And the circuit session input A is "101"
    And the circuit session input B is "11"
    And the circuit session operator is "+"
    When I compute from the calculator screen
    Then the active calculator screen is "CIRCUIT"
    And the current wire "a[0]" is "1"
    And the current wire "b[0]" is "1"
    When I advance the circuit clock
    Then playback is at tick 1 and playing
    And the current wire "sum[0]" is "0"
    And the current wire "carry[1]" is "1"
    And the current narration phase is "ADD"
    When I return to the calculator
    Then the active calculator screen is "CALCULATOR"
    And the circuit playback is paused

  Scenario: A zero divisor stays on the calculator screen
    Given a circuit playback session is initialized
    And the circuit session input A is "111011"
    And the circuit session input B is ""
    And the circuit session operator is "/"
    When I compute from the calculator screen
    Then the active calculator screen is "CALCULATOR"
    And the circuit session error is "Division by zero."
    And no circuit trace is loaded

  Scenario: Enter starts a circuit and Escape returns to the calculator
    Given a circuit playback session is initialized
    And the circuit session input A is "1"
    And the circuit session input B is "1"
    And the circuit session operator is "+"
    When I press the session key "Enter"
    Then the active calculator screen is "CIRCUIT"
    And playback is playing at tick 0
    When I press the session key "Escape"
    Then the active calculator screen is "CALCULATOR"
    And the circuit playback is paused
