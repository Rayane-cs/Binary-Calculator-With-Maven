Feature: Binary subtraction
  As a student
  I want to subtract two 16-bit binary values
  So that I can see two's-complement subtraction through the shared adder

  Scenario Outline: Subtract binary values in a selected mode
    Given the subtraction calculator is in <mode> mode
    And subtraction A is "<a>"
    And subtraction B is "<b>"
    When I compute subtraction
    Then the subtraction result is "<result>"
    And flag C means no borrow and is <carry>
    And subtraction flag V is <overflow>
    And subtraction flag Z is <zero>
    And subtraction flag N is <negative>
    And the trace contains INVERT followed by ADD phases
    And the inverted operand uses NOT gate events

    Examples:
      | mode     | a                | b                | result           | carry | overflow | zero | negative |
      | unsigned | 111011           | 101111           | 1100             | 1     | 0        | 0    | 0        |
      | signed   | 1                | 10               | 1111111111111111 | 0     | 0        | 0    | 1        |
      | signed   | 1010             | 1010             | 0                | 1     | 0        | 1    | 0        |
      | signed   | 1000000000000000 | 1                | 111111111111111  | 1     | 1        | 0    | 0        |
      | signed   | 0111111111111111 | 1111111111111111 | 1000000000000000 | 0     | 1        | 0    | 1        |
      | unsigned | 0                | 1                | 1111111111111111 | 0     | 1        | 0    | 1        |
      | unsigned | 1111111111111111 | 1                | 1111111111111110 | 1     | 0        | 0    | 1        |
