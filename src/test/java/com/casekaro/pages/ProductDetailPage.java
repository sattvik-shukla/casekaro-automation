package com.casekaro.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.assertj.core.api.Assertions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.SkipException;

public class ProductDetailPage {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProductDetailPage.class);
    private static final Pattern PRICE_PATTERN = Pattern.compile("\\u20B9\\s*([\\d,.]+)");

    private final Page page;
    private final Locator materialFieldset;
    private final Locator materialHardOption;
    private final Locator materialSoftOption;
    private final Locator materialGlassOption;
    private final Locator addToCartButton;
    private final Locator productTitle;
    private final Locator productPrice;
    private final Locator cartPanel;
    private final Locator verificationMessage;

    public ProductDetailPage(Page page) {
        this.page = page;
        this.materialFieldset = page.locator("variant-selects fieldset:visible").filter(
                new Locator.FilterOptions().setHasText(Pattern.compile("^\\s*Material\\b", Pattern.CASE_INSENSITIVE)));
        this.materialHardOption = page.locator("input[name='Material'][value='Hard'] + label").first();
        this.materialSoftOption = page.locator("input[name='Material'][value='Soft'] + label").first();
        this.materialGlassOption = page.locator("input[name='Material'][value='Glass'] + label").first();
        this.addToCartButton = page.locator("product-form button[name='add']:visible").first();
        this.productTitle = page.locator(".product__title h1, .product__title h2").first();
        this.productPrice = page.locator(".price__container .price-item--sale, .price__container .price-item--regular").first();
        this.cartPanel = page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Your cart").setExact(true));
        this.verificationMessage = page.getByText("Your connection needs to be verified before you can proceed");
    }

    public void waitForDialog() {
        skipIfVerificationInterstitialPresent("product detail form");
        addToCartButton.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
    }

    public boolean isDialogVisible() {
        return addToCartButton.count() > 0 && addToCartButton.isVisible();
    }

    public void assertRequiredMaterialVariantsAvailable() {
        List<String> discoveredVariants = getAvailableMaterialVariants();
        Assertions.assertThat(discoveredVariants)
                .as("Visible material variants for the selected product")
                .contains("Hard", "Soft", "Glass");
    }

    public void selectMaterial(String material) {
        LOGGER.info("Selecting material {}", material);
        switch (material) {
            case "Hard" -> clickMaterialOption(materialHardOption, "Hard");
            case "Soft" -> clickMaterialOption(materialSoftOption, "Soft");
            case "Glass" -> clickMaterialOption(materialGlassOption, "Glass");
            default -> throw new IllegalArgumentException("Unsupported material: " + material);
        }
    }

    public void clickAddToCart() {
        LOGGER.info("Clicking the visible product add-to-cart button");
        addToCartButton.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
        addToCartButton.click();
        cartPanel.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
    }

    public String getProductTitle() {
        return productTitle.textContent().trim();
    }

    public String getCurrentPrice() {
        Matcher matcher = PRICE_PATTERN.matcher(productPrice.textContent().trim());
        String currentPrice = "";
        while (matcher.find()) {
            currentPrice = "\u20B9" + matcher.group(1);
        }
        return currentPrice;
    }

    public void addMaterialToCart(String material, int existingCartItemCount) {
        waitForDialog();
        String beforePrice = getCurrentPrice();
        selectMaterial(material);
        String updatedPrice = getCurrentPrice();
        Assertions.assertThat(updatedPrice)
                .as("Price after selecting material " + material)
                .isNotBlank();
        LOGGER.debug("Price moved from {} to {} for material {}", beforePrice, updatedPrice, material);
        clickAddToCart();
        LOGGER.debug("Waiting for cart row count to exceed {}", existingCartItemCount);
        page.waitForFunction(
                "(expectedCount) => document.querySelectorAll('li.cart-item, tr.cart-item, tbody tr').length > expectedCount",
                existingCartItemCount);
    }

    private void skipIfVerificationInterstitialPresent(String context) {
        if (verificationMessage.count() > 0 && verificationMessage.isVisible()) {
            throw new SkipException("Cloudflare verification page blocked " + context
                    + ". Scenario skipped due to live-site protection, not because of a framework defect.");
        }
    }

    private void clickMaterialOption(Locator preferredLocator, String material) {
        if (preferredLocator.count() > 0 && preferredLocator.first().isVisible()) {
            preferredLocator.first().click();
            return;
        }

        Pattern materialPattern = Pattern.compile("^\\s*" + Pattern.quote(material) + "\\b", Pattern.CASE_INSENSITIVE);
        Locator visibleExactText = page.getByText(materialPattern)
                .all()
                .stream()
                .filter(Locator::isVisible)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Unable to find visible material option " + material));
        visibleExactText.click();
    }

    private List<String> getAvailableMaterialVariants() {
        return materialFieldset.locator("label")
                .allTextContents()
                .stream()
                .map(this::normalizeVariantLabel)
                .filter(text -> !text.isBlank())
                .distinct()
                .toList();
    }

    private String normalizeVariantLabel(String rawText) {
        String normalized = rawText == null ? "" : rawText.replace('\u00A0', ' ').trim();
        normalized = normalized.replaceAll("(?i)variant sold out or unavailable", "");
        normalized = normalized.replaceAll("\\s+", " ").trim();

        if (normalized.toLowerCase().startsWith("hard")) {
            return "Hard";
        }
        if (normalized.equalsIgnoreCase("soft") || normalized.toLowerCase().endsWith(" soft")) {
            return "Soft";
        }
        if (normalized.toLowerCase().startsWith("glass")) {
            return "Glass";
        }

        return normalized;
    }
}
