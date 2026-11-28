Feature: Binary modulo
  As a student
  I want the remainder from binary division
  So that its sign follows the dividend

  Scenario Outline: Find the remainder in a selected mode
    Given the modulo unit is in <mode> mode
    And the modulo dividend is "<dividend>"
    And the modulo divisor is "<divisor>"
    When I calculate the remainder
    Then the modulo result is "<remainder>"
    And the modulo trace is a short DIVIDE summary

    Examples:
      | mode     | dividend         | divisor          | remainder        |
      | unsigned | 111011           | 101              | 100              |
      | signed   | 1111111111000101 | 101              | 1111111111111100 |
      | signed   | 111011           | 1111111111111011 | 100              |
      | signed   | 1111111111000101 | 1111111111111011 | 1111111111111100 |

  Scenario: Modulo by zero is an error
    Given the modulo unit is in unsigned mode
    And the modulo dividend is "111011"
    And the modulo divisor is "0"
    When I calculate the remainder
    Then modulo fails with "Division by zero."
