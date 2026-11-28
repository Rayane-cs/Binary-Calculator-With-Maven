Feature: Input validation
  As a calculator user
  I want unsupported keys ignored
  So that only binary digits enter bit cells

  Scenario Outline: Invalid keys do not change the focused bit
    Given the input validation model is initialized
    When I click bit 4 of A for validation
    And I type input key "<key>"
    Then the validated A input is "0000000000010000"

    Examples:
      | key      |
      | x        |
      | 2        |
      | Backspace|
