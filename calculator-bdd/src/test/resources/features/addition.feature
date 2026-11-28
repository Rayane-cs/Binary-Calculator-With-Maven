Feature: Binary addition
  As a student
  I want to add two 16-bit binary values
  So that I can see the result and the arithmetic flags

  Scenario Outline: Add binary values in a selected mode
    Given the calculator is in <mode> mode
    And A is "<a>"
    And B is "<b>"
    When I compute "+"
    Then the result is "<result>"
    And the carry cell is <carry>
    And flag C is <carry>
    And flag V is <overflow>
    And flag Z is <zero>
    And flag N is <negative>

    Examples:
      | mode     | a                | b                | result           | carry | overflow | zero | negative |
      | unsigned | 111011           | 101111           | 1101010          | 0     | 0        | 0    | 0        |
      | unsigned | 01010            | 11101            | 100111           | 0     | 0        | 0    | 0        |
      | unsigned |                  | 1                | 1                | 0     | 0        | 0    | 0        |
      | unsigned | 1111111111111111 | 1                | 0                | 1     | 1        | 1    | 0        |
      | signed   | 0111111111111111 | 1                | 1000000000000000 | 0     | 1        | 0    | 1        |
