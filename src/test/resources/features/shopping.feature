@regression
Feature: iPhone 16 Pro Case Shopping Flow on Casekaro
  As a customer visiting casekaro.com
  I want to search for iPhone 16 Pro cases and add all material variants to my cart
  So that I can compare and purchase the best case for my phone

  Background:
    Given I navigate to "https://casekaro.com"
    And I click on "Mobile Covers" from the top navigation

  @smoke @search
  Scenario: Navigate to Mobile Covers and search for Apple products
    When I scroll down to the phone model search section
    And I click the search box and type "Apple"
    And I click the search button
    Then only Apple product results should be visible
    And Samsung products should not be visible
    And OnePlus products should not be visible
    And Xiaomi products should not be visible

  @smoke @autocomplete
  Scenario: Select iPhone 16 Pro from autocomplete without selecting Pro Max
    When I scroll down to the phone model search section
    And I type "iPhone 16 Pro" in the phone model search box
    And I wait for the autocomplete dropdown to appear
    Then the dropdown should contain "iPhone 16 Pro" as an option
    When I click specifically on "iPhone 16 Pro" from the dropdown
    Then I should see iPhone 16 Pro cases in the product grid
    And I should NOT see iPhone 16 Pro Max cases in the results

  @smoke @cart
  Scenario: Add all 3 material variants of first product to cart in one flow
    When I scroll down to the phone model search section
    And I type "iPhone 16 Pro" in the phone model search box
    And I wait for the autocomplete dropdown to appear
    And I click specifically on "iPhone 16 Pro" from the dropdown
    And I click "Choose Options" on the first product card
    And I add all 3 materials to the cart
    Then the cart count should increase

  @cart @validation
  Scenario: Validate all 3 materials are present in cart and print details
    When I scroll down to the phone model search section
    And I type "iPhone 16 Pro" in the phone model search box
    And I wait for the autocomplete dropdown to appear
    And I click specifically on "iPhone 16 Pro" from the dropdown
    And I click "Choose Options" on the first product card
    And I add all 3 materials to the cart
    And I open the cart
    Then the cart should contain 3 items
    And the cart should have an item with material "Hard"
    And the cart should have an item with material "Soft"
    And the cart should have an item with material "Glass"
    And I print all cart item details to the console

  @negative
  Scenario Outline: Searching for unsupported brand should show no results
    When I scroll down to the phone model search section
    And I click the search box and type "<brand>"
    And I click the search button
    Then no <brand> product results should be visible

    Examples:
      | brand   |
      | Samsung |
      | OnePlus |
      | Xiaomi  |

  @negative
  Scenario: Searching with empty string should not crash
    When I scroll down to the phone model search section
    And I click the search box and type ""
    And I click the search button
    Then the page should still be functional and not crash

  @negative
  Scenario: Searching for invalid model shows no results
    When I scroll down to the phone model search section
    And I type "xyz99999invalid" in the phone model search box
    And I wait briefly for autocomplete
    Then no autocomplete results should appear
