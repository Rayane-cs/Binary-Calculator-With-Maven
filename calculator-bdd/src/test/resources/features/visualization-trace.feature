Feature: Addition visualization trace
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
