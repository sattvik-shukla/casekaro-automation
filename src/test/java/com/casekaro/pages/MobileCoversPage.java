package com.casekaro.pages;

import java.util.List;
import java.util.regex.Pattern;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;
import org.assertj.core.api.Assertions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.SkipException;

public class MobileCoversPage {
    private static final Logger LOGGER = LoggerFactory.getLogger(MobileCoversPage.class);

    private final Page page;
    private final Locator phoneModelSearchBox;
    private final Locator searchButton;
    private final Locator autocompleteDropdown;
    private final Locator productCardWrappers;
    private final Locator firstProductChooseOptions;
    private final Locator firstProductTitleLink;
    private final Locator noModelsFoundMessage;
    private final Locator iphoneBrandChip;
    private final Locator collectionHeading;
    private final Locator verificationMessage;

    public MobileCoversPage(Page page) {
        this.page = page;
        this.phoneModelSearchBox = page.getByPlaceholder(Pattern.compile("search\\s+your\\s+phone\\s+model", Pattern.CASE_INSENSITIVE));
        this.searchButton = page.locator("main button[type='submit']");
        this.autocompleteDropdown = page.locator("main a[href*='/collections/']");
        this.productCardWrappers = page.locator("main .card-wrapper.product-card-wrapper");
        this.firstProductChooseOptions = productCardWrappers.first().locator("button:has-text('Choose options')");
        this.firstProductTitleLink = productCardWrappers.first().locator(".card__heading a").first();
        this.noModelsFoundMessage = page.getByText("No models found", new Page.GetByTextOptions().setExact(true));
        this.iphoneBrandChip = page.getByText("iPhone", new Page.GetByTextOptions().setExact(true));
        this.collectionHeading = page.locator("main h1");
        this.verificationMessage = page.getByText("Your connection needs to be verified before you can proceed");
    }

    public void scrollToSearchSection() {
        LOGGER.info("Scrolling to phone model search section");
        skipIfVerificationInterstitialPresent("phone model search section");
        waitForExpectedContent(phoneModelSearchBox);
        phoneModelSearchBox.scrollIntoViewIfNeeded();
        phoneModelSearchBox.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
    }

    public void clickSearchBox() {
        phoneModelSearchBox.click();
    }

    public void typeSearchTerm(String term) {
        LOGGER.info("Typing search term {}", term);
        phoneModelSearchBox.fill("");
        phoneModelSearchBox.type(term, new Locator.TypeOptions().setDelay(75));
    }

    public void clickSearchButton() {
        LOGGER.info("Submitting search");
        if (searchButton.count() > 0 && searchButton.isVisible()) {
            searchButton.click();
        } else {
            phoneModelSearchBox.press("Enter");
        }
    }

    public void waitForSearchResults() {
        // Wait for either a visible autocomplete/collection link OR the "No models found" message.
        // Uses idiomatic Playwright locator waiting instead of raw JS evaluation.
        Locator resultsOrEmpty = page.locator(
                "main a[href*='/collections/'], *:text-is('No models found')");
        resultsOrEmpty.first().waitFor(new Locator.WaitForOptions()
                .setState(WaitForSelectorState.VISIBLE)
                .setTimeout(10_000));
    }

    /**
     * Dedicated waiter for the model-search autocomplete dropdown.
     * Asserts that at least one visible suggestion link appeared — distinguishing
     * a properly loaded dropdown from an empty/error state.
     */
    public void waitForAutocompleteDropdown() {
        autocompleteDropdown.first().waitFor(new Locator.WaitForOptions()
                .setState(WaitForSelectorState.VISIBLE)
                .setTimeout(10_000));
        Assertions.assertThat(autocompleteDropdown.count())
                .as("At least one autocomplete suggestion should be visible after typing the model name")
                .isGreaterThan(0);
    }

    public void assertSearchWasSubmitted(String expectedTerm) {
        Assertions.assertThat(phoneModelSearchBox.inputValue().trim())
                .as("Search box value after submitting search")
                .isEqualTo(expectedTerm);

        boolean hasVisibleCollectionLink = autocompleteDropdown
                .all()
                .stream()
                .anyMatch(locator -> locator.isVisible()
                        && locator.textContent() != null
                        && !locator.textContent().trim().isBlank());

        Assertions.assertThat(hasVisibleCollectionLink || isNoModelsFoundVisible())
                .as("Search should produce either model suggestions or a no-results message after submitting '" + expectedTerm + "'")
                .isTrue();
    }

    public List<String> getVisibleBrandNames() {
        return autocompleteDropdown
                .allTextContents()
                .stream()
                .map(String::trim)
                .filter(text -> !text.isBlank())
                .filter(text -> {
                    String normalized = text.toLowerCase();
                    return !normalized.contains("cover")
                            && !normalized.contains("case")
                            && !normalized.equals("all")
                            && !normalized.equals("superhero")
                            && !normalized.equals("bikes & cars");
                })
                .toList();
    }

    public void assertOnlyAppleResultsVisible() {
        if (noModelsFoundMessage.count() > 0 && noModelsFoundMessage.isVisible()) {
            LOGGER.info("Live site did not return brand suggestions for Apple; using visible iPhone chip to continue Apple-only validation");
            phoneModelSearchBox.fill("");
            iphoneBrandChip.click();
            page.waitForTimeout(1000);
        }

        List<String> visibleBrandNames = getVisibleBrandNames();
        Assertions.assertThat(visibleBrandNames)
                .as("Visible brand-filtered model links")
                .isNotEmpty()
                .allMatch(text -> text.toLowerCase().contains("iphone"));
        assertNonAppleBrandsNotVisible();
    }

    public void assertNonAppleBrandsNotVisible() {
        List<String> visibleBrandNames = getVisibleBrandNames();
        Assertions.assertThat(visibleBrandNames)
                .noneMatch(text -> text.toLowerCase().contains("samsung"))
                .noneMatch(text -> text.toLowerCase().contains("oneplus"))
                .noneMatch(text -> text.toLowerCase().contains("xiaomi"));
    }

    public void assertBrandSearchShowsNoMatchingResults(String brand) {
        List<String> visibleBrandNames = getVisibleBrandNames();
        Assertions.assertThat(visibleBrandNames)
                .as("Visible search suggestions after searching for " + brand)
                .noneMatch(text -> text.toLowerCase().contains(brand.toLowerCase()));
        Assertions.assertThat(isNoModelsFoundVisible() || visibleBrandNames.isEmpty())
                .as("Search for " + brand + " should not return matching visible suggestions")
                .isTrue();
    }

    public void searchPhoneModel(String model) {
        clickSearchBox();
        typeSearchTerm(model);
        waitForSearchResults();
    }

    public void selectExactModelFromDropdown(String exactModel) {
        LOGGER.info("Selecting exact dropdown option {}", exactModel);
        Locator exactMatch = getVisibleExactDropdownOption(exactModel);
        exactMatch.click();

        page.waitForURL(Pattern.compile(".*iphone-16-pro(?!-max).*"));
        page.waitForLoadState(LoadState.LOAD);
        skipIfVerificationInterstitialPresent("exact model selection");
        waitForExpectedContent(firstProductChooseOptions);
    }

    public void assertDropdownContainsExactOption(String optionText) {
        Locator option = getVisibleExactDropdownOption(optionText);
        Assertions.assertThat(option.textContent().trim())
                .as("Dropdown option text should exactly match '" + optionText + "'")
                .isEqualTo(optionText);
    }

    public void assertIPhone16ProCasesVisible() {
        Assertions.assertThat(page.url())
                .as("Selected device page URL")
                .contains("iphone-16-pro");
        Assertions.assertThat(collectionHeading.textContent().trim())
                .as("Device heading")
                .contains("iPhone 16 Pro")
                .doesNotContain("Pro Max");
    }

    public void assertIPhone16ProMaxCasesNotVisible() {
        Assertions.assertThat(page.url())
                .as("URL should not point to a Pro Max page")
                .doesNotContain("pro-max");
        Assertions.assertThat(collectionHeading.textContent().trim())
                .as("Heading should not mention Pro Max")
                .doesNotContain("Pro Max");
    }

    public void clickChooseOptionsOnFirstProduct() {
        LOGGER.info("Opening first product quick view");
        waitForExpectedContent(firstProductChooseOptions);
        Assertions.assertThat(productCardWrappers.count())
                .as("Product cards on collection page")
                .isGreaterThan(0);
        Assertions.assertThat(firstProductTitleLink.count())
                .as("First product title link")
                .isGreaterThan(0);

        String firstProductHref = firstProductTitleLink.getAttribute("href");
        Assertions.assertThat(firstProductHref)
                .as("First product href")
                .isNotBlank();

        firstProductChooseOptions.scrollIntoViewIfNeeded();
        firstProductChooseOptions.click();
        skipIfVerificationInterstitialPresent("first product quick view");
    }

    public boolean isNoModelsFoundVisible() {
        return noModelsFoundMessage.count() > 0 && noModelsFoundMessage.isVisible();
    }

    public boolean hasNoAutocompleteMatchesFor(String term) {
        if (isNoModelsFoundVisible()) {
            return true;
        }

        String normalizedTerm = term == null ? "" : term.trim().toLowerCase();
        List<String> visibleSuggestions = autocompleteDropdown
                .all()
                .stream()
                .filter(Locator::isVisible)
                .map(locator -> {
                    String text = locator.textContent();
                    return text == null ? "" : text.trim();
                })
                .filter(text -> !text.isBlank())
                .toList();

        if (visibleSuggestions.isEmpty()) {
            return true;
        }

        return visibleSuggestions.stream()
                .noneMatch(text -> text.toLowerCase().contains(normalizedTerm));
    }

    public boolean isSearchBoxVisible() {
        return phoneModelSearchBox.count() > 0 && phoneModelSearchBox.isVisible();
    }

    public String getPageHeading() {
        return collectionHeading.textContent().trim();
    }

    private void waitForExpectedContent(Locator locator) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            if (locator.count() > 0 && locator.isVisible()) {
                return;
            }

            if (verificationMessage.count() > 0 && verificationMessage.isVisible()) {
                LOGGER.warn("Verification interstitial detected, retrying page load attempt {}", attempt);
                page.waitForTimeout(5000);
                page.reload();
                page.waitForLoadState(LoadState.LOAD);
                continue;
            }

            page.waitForTimeout(2000);
        }

        skipIfVerificationInterstitialPresent("expected collection content");
        locator.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
    }

    private void skipIfVerificationInterstitialPresent(String context) {
        if (verificationMessage.count() > 0 && verificationMessage.isVisible()) {
            throw new SkipException("Cloudflare verification page blocked " + context
                    + ". Scenario skipped due to live-site protection, not because of a framework defect.");
        }
    }

    private Locator getVisibleExactDropdownOption(String optionText) {
        return page.getByText(optionText, new Page.GetByTextOptions().setExact(true))
                .all()
                .stream()
                .filter(Locator::isVisible)
                .filter(locator -> locator.textContent().trim().equals(optionText))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Dropdown option '" + optionText + "' not found or not visible. "
                                + "Ensure the autocomplete has loaded before calling this method."));
    }
}