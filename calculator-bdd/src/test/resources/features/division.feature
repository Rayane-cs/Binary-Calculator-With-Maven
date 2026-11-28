Feature: Binary division
  As a student
  I want to divide two 16-bit binary values
  So that I can see an integer quotient, two fractional bits, and the remainder

  Scenario Outline: Divide binary values in a selected mode
    Given the divider is in <mode> mode
    And the dividend is "<dividend>"
    And the divisor is "<divisor>"
    When I divide
    Then the division display is "<display>"
    And the division remainder is "<remainder>"
    And the division flag V is <overflow>
    And the division trace is a short DIVIDE summary

    Examples:
      | mode     | dividend         | divisor          | display                  | remainder        | overflow |
      | unsigned | 111011           | 101              | 1011.11                  | 100              | 0        |
      | unsigned | 1100             | 10               | 110.00                   | 0                | 0        |
      | unsigned | 0                | 101              | 0.00                     | 0                | 0        |
      | signed   | 1111111111111001 | 10               | 1111111111111100.10      | 1111111111111111 | 0        |
      | signed   | 111              | 1111111111111110 | 1111111111111100.10      | 1                | 0        |
      | signed   | 1000000000000000 | 1111111111111111 | 1000000000000000.00      | 0                | 1        |

  Scenario: Division by zero is an error
    Given the divider is in unsigned mode
    And the dividend is "111011"
    And the divisor is "0"
    When I divide
    Then division fails with "Division by zero."
