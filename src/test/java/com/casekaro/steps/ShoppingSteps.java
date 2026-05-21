package com.casekaro.steps;

import java.util.List;

import com.casekaro.pages.CartPage;
import com.casekaro.pages.HomePage;
import com.casekaro.pages.MobileCoversPage;
import com.casekaro.pages.ProductDetailPage;
import com.casekaro.utils.PlaywrightManager;
import com.microsoft.playwright.Page;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.qameta.allure.Step;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.SoftAssertions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ShoppingSteps {
    private static final Logger LOGGER = LoggerFactory.getLogger(ShoppingSteps.class);

    private final Page page;
    private final HomePage homePage;
    private final MobileCoversPage mobileCoversPage;
    private final ProductDetailPage productDetailPage;
    private final CartPage cartPage;

    private int lastCartCountBefore;
    private int lastCartCountAfter;
    private String lastSearchTerm;
    private String selectedProductTitle;
    private SoftAssertions cartSoftAssert;

    public ShoppingSteps() {
        if (PlaywrightManager.getPage() == null) {
            PlaywrightManager.initBrowser();
        }
        this.page = PlaywrightManager.getPage();
        this.homePage = new HomePage(page);
        this.mobileCoversPage = new MobileCoversPage(page);
        this.productDetailPage = new ProductDetailPage(page);
        this.cartPage = new CartPage(page);
        this.cartSoftAssert = new SoftAssertions();
    }

    @Step("Navigate to {0}")
    @Given("I navigate to {string}")
    public void iNavigateTo(String url) {
        LOGGER.info("Navigating to {}", url);
        homePage.navigateTo(url);
        Assertions.assertThat(page.url()).contains("casekaro.com");
    }

    @Step("Click Mobile Covers from top navigation")
    @And("I click on {string} from the top navigation")
    public void iClickOnFromTheTopNavigation(String navItem) {
        LOGGER.info("Clicking nav item {}", navItem);
        homePage.clickMobileCovers();
        Assertions.assertThat(page.url()).contains("/pages/phone-cases-by-model");
    }

    @Step("Scroll to phone model search section")
    @When("I scroll down to the phone model search section")
    public void iScrollDownToThePhoneModelSearchSection() {
        mobileCoversPage.scrollToSearchSection();
        Assertions.assertThat(mobileCoversPage.isSearchBoxVisible()).isTrue();
    }

    @Step("Click the search box and type {0}")
    @And("I click the search box and type {string}")
    public void iClickTheSearchBoxAndType(String term) {
        lastSearchTerm = term;
        mobileCoversPage.clickSearchBox();
        mobileCoversPage.typeSearchTerm(term);
    }

    @Step("Click the search button")
    @And("I click the search button")
    public void iClickTheSearchButton() {
        mobileCoversPage.clickSearchButton();
        mobileCoversPage.waitForSearchResults();
        if (lastSearchTerm != null && !lastSearchTerm.isBlank()) {
            mobileCoversPage.assertSearchWasSubmitted(lastSearchTerm);
        }
    }

    @Step("Only Apple product results should be visible")
    @Then("only Apple product results should be visible")
    public void onlyAppleProductResultsShouldBeVisible() {
        mobileCoversPage.assertOnlyAppleResultsVisible();
    }

    @Step("{0} products should not be visible")
    @And("{word} products should not be visible")
    public void productsShouldNotBeVisible(String brand) {
        List<String> visibleBrandNames = mobileCoversPage.getVisibleBrandNames();
        Assertions.assertThat(visibleBrandNames)
                .as("Visible brand-filtered model names")
                .noneMatch(text -> text.toLowerCase().contains(brand.toLowerCase()));
    }

    @Step("Type {0} in the phone model search box")
    @And("I type {string} in the phone model search box")
    public void iTypeInThePhoneModelSearchBox(String model) {
        lastSearchTerm = model;
        mobileCoversPage.searchPhoneModel(model);
    }

    @Step("Wait for the autocomplete dropdown to appear")
    @And("I wait for the autocomplete dropdown to appear")
    public void iWaitForTheAutocompleteDropdownToAppear() {
        // waitForSearchResults() waits for collection links or "No models found" — correct for
        // model-search autocomplete since the dropdown IS those collection links.
        // We additionally assert at least one visible suggestion appeared.
        mobileCoversPage.waitForAutocompleteDropdown();
    }

    @Step("The dropdown should contain {0}")
    @Then("the dropdown should contain {string} as an option")
    public void theDropdownShouldContainAsAnOption(String optionText) {
        mobileCoversPage.assertDropdownContainsExactOption(optionText);
    }

    @Step("Click specifically on {0} from the dropdown")
    @When("I click specifically on {string} from the dropdown")
    public void iClickSpecificallyOnFromTheDropdown(String model) {
        mobileCoversPage.selectExactModelFromDropdown(model);
    }

    @Step("Verify iPhone 16 Pro cases are visible")
    @Then("I should see iPhone 16 Pro cases in the product grid")
    public void iShouldSeeIPhone16ProCasesInTheProductGrid() {
        mobileCoversPage.assertIPhone16ProCasesVisible();
    }

    @Step("Verify iPhone 16 Pro Max cases are not visible")
    @And("I should NOT see iPhone 16 Pro Max cases in the results")
    public void iShouldNotSeeIPhone16ProMaxCasesInTheResults() {
        mobileCoversPage.assertIPhone16ProMaxCasesNotVisible();
    }

    @Step("Click Choose Options on the first product card")
    @And("I click {string} on the first product card")
    public void iClickOnTheFirstProductCard(String buttonText) {
        LOGGER.info("Clicking first product {}", buttonText);
        mobileCoversPage.clickChooseOptionsOnFirstProduct();
        productDetailPage.waitForDialog();
        productDetailPage.assertRequiredMaterialVariantsAvailable();
        selectedProductTitle = productDetailPage.getProductTitle();
    }

    @Step("Select material {0} and add to cart")
    @When("I select material {string} and add to cart")
    public void iSelectMaterialAndAddToCart(String material) {
        lastCartCountBefore = cartPage.getCurrentCartCount();
        productDetailPage.addMaterialToCart(material, lastCartCountBefore);
        lastCartCountAfter = cartPage.getCurrentCartCount();
    }

    @Step("Validate cart count increased")
    @Then("the cart count should increase")
    public void theCartCountShouldIncrease() {
        Assertions.assertThat(lastCartCountAfter)
                .as("Cart count after add to cart")
                .isGreaterThan(lastCartCountBefore);
    }

    @Step("Add Hard, Soft, and Glass materials to the cart")
    @And("I add all 3 materials to the cart")
    public void iAddAll3MaterialsToTheCart() {
        List<String> materials = List.of("Hard", "Soft", "Glass");

        for (int index = 0; index < materials.size(); index++) {
            String material = materials.get(index);
            if (index > 0) {
                cartPage.closeCartIfOpen();
                if (!productDetailPage.isDialogVisible()) {
                    mobileCoversPage.clickChooseOptionsOnFirstProduct();
                    productDetailPage.waitForDialog();
                    productDetailPage.assertRequiredMaterialVariantsAvailable();
                }
            }

            int beforeCount = cartPage.getCurrentCartCount();
            productDetailPage.addMaterialToCart(material, beforeCount);
            int afterCount = cartPage.getCurrentCartCount();
            Assertions.assertThat(afterCount)
                    .as("Cart count should increment for material " + material)
                    .isGreaterThan(beforeCount);
        }
    }

    @Step("Open the cart")
    @And("I open the cart")
    public void iOpenTheCart() {
        cartPage.openCart();
        cartSoftAssert = new SoftAssertions();
    }

    @Step("Validate the cart contains 3 items")
    @Then("the cart should contain 3 items")
    public void theCartShouldContain3Items() {
        Assertions.assertThat(cartPage.getAllCartItems().size())
                .as("Expected exactly 3 items in the cart")
                .isEqualTo(3);
        Assertions.assertThat(selectedProductTitle)
                .as("Selected product title before cart validation")
                .isNotBlank();
        cartPage.assertAllItemsMatchProduct(selectedProductTitle);
    }

    @Step("Validate cart has material {0}")
    @And("the cart should have an item with material {string}")
    public void theCartShouldHaveAnItemWithMaterial(String material) {
        List<String> materials = cartPage.getAllCartItems().stream().map(CartPage.CartItem::material).toList();
        cartSoftAssert.assertThat(materials)
                .as(material + " material should be present in cart")
                .contains(material);
    }

    @Step("Print all cart item details to console")
    @And("I print all cart item details to the console")
    public void iPrintAllCartItemDetailsToTheConsole() {
        cartPage.printCartItemsToConsole();
        cartSoftAssert.assertAll();
    }

    @Step("Validate no search results for {0}")
    @Then("no {word} product results should be visible")
    public void noBrandProductResultsShouldBeVisible(String brand) {
        mobileCoversPage.assertBrandSearchShowsNoMatchingResults(brand);
    }

    @Step("Validate page remains functional after empty search")
    @Then("the page should still be functional and not crash")
    public void thePageShouldStillBeFunctionalAndNotCrash() {
        Assertions.assertThat(mobileCoversPage.isSearchBoxVisible()).isTrue();
        Assertions.assertThat(mobileCoversPage.getPageHeading()).contains("Phone Cases by Model");
    }

    @Step("Wait briefly for autocomplete")
    @And("I wait briefly for autocomplete")
    public void iWaitBrieflyForAutocomplete() {
        page.waitForTimeout(1000);
    }

    @Step("Validate no autocomplete results appear")
    @Then("no autocomplete results should appear")
    public void noAutocompleteResultsShouldAppear() {
        Assertions.assertThat(mobileCoversPage.hasNoAutocompleteMatchesFor(lastSearchTerm))
                .as("No autocomplete suggestions should match invalid model '" + lastSearchTerm + "'")
                .isTrue();
    }
}
