Feature: Number modes and arithmetic flags
  As a calculator user
  I want to switch signed and unsigned interpretation
  So that decimal equivalents and arithmetic flags match the selected mode

  Scenario Outline: Toggling mode updates decimal equivalents
    Given a mode calculator is initialized in <mode> mode
    And mode input A is "<a>"
    And mode input B is "<b>"
    Then decimal A is <decimalA>
    And decimal B is <decimalB>
    When I toggle signed and unsigned mode
    Then calculator mode is <otherMode>
    And decimal A is <otherDecimalA>
    And decimal B is <otherDecimalB>

    Examples:
      | mode     | a                | b                | decimalA | decimalB | otherMode | otherDecimalA | otherDecimalB |
      | signed   | 1111111111111111 | 1000000000000000 | -1       | -32768   | UNSIGNED  | 65535         | 32768         |
      | unsigned | 1111111111111111 | 1000000000000000 | 65535    | 32768    | SIGNED    | -1            | -32768        |

  Scenario: Signed overflow updates result flags
    Given a mode calculator is initialized in SIGNED mode
    And mode input A is "0111111111111111"
    And mode input B is "1"
    And the mode operator is "+"
    When I press Enter in the mode calculator
    Then the mode result is "1000000000000000"
    And the mode flag V is true
    And the mode flag N is true
    And the mode flag Z is false

  Scenario: Division by zero leaves an error without a result or trace
    Given a mode calculator is initialized in UNSIGNED mode
    And mode input A is "111011"
    And mode input B is "0"
    And the mode operator is "/"
    When I press Enter in the mode calculator
    Then calculator error is "Division by zero."
    And the mode calculator has no result or trace
