Feature: Binary multiplication
  As a student
  I want to multiply two 16-bit binary values
  So that I can see the partial products and adder rows

  Scenario Outline: Multiply binary values in a selected mode
    Given the multiplier is in <mode> mode
    And multiplier A is "<a>"
    And multiplier B is "<b>"
    When I multiply
    Then the low 16-bit result is "<result>"
    And multiplication flag V is <overflow>
    And the trace contains PARTIAL_PRODUCTS followed by SUM_ROWS phases
    And the trace contains all 256 partial-product AND gates

    Examples:
      | mode     | a                | b                | result           | overflow |
      | unsigned | 111011           | 101111           | 101011010101     | 0        |
      | unsigned | 111101           | 0                | 0                | 0        |
      | unsigned | 111101           | 1                | 111101           | 0        |
      | signed   | 1111111111111111 | 10               | 1111111111111110 | 0        |
      | signed   | 1111111111111110 | 1111111111111111 | 10               | 0        |
      | signed   | 0100000000000000 | 10               | 1000000000000000 | 1        |
      | unsigned | 1111111111111111 | 10               | 1111111111111110 | 1        |
