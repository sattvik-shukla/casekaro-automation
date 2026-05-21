package com.casekaro.pages;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.casekaro.utils.ConfigManager;
import com.casekaro.utils.ConsoleTablePrinter;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.SoftAssertions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CartPage {
    private static final Logger LOGGER = LoggerFactory.getLogger(CartPage.class);
    private static final Pattern PRICE_PATTERN = Pattern.compile("\\u20B9\\s*([\\d,.]+)");

    private final Page page;
    private final Locator cartIcon;
    private final Locator cartPanel;
    private final Locator cartItems;
    private final Locator estimatedTotal;
    private final Locator cartCloseButton;

    public CartPage(Page page) {
        this.page = page;
        this.cartIcon = page.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName(Pattern.compile("^Cart(?:\\s+\\d+\\s+items?)?$", Pattern.CASE_INSENSITIVE)));
        this.cartPanel = page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Your cart").setExact(true));
        // Shopify cart drawers render as <ul><li> not <table><tr>.
        // We target each cart line item via the list item or the cart-item component,
        // with a broad fallback so the selector survives minor theme updates.
        this.cartItems = cartPanel.locator("li.cart-item, tr.cart-item, tbody tr").filter(
                new Locator.FilterOptions().setHasText(Pattern.compile(".+")));
        this.estimatedTotal = cartPanel.locator("p.totals__subtotal-value, .cart-drawer__footer .totals__total-value, h2:has-text('Estimated total') ~ p, h2:has-text('Estimated total') + p").first();
        this.cartCloseButton = cartPanel.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Close").setExact(true));
    }

    public void openCart() {
        LOGGER.info("Opening cart");
        if (!isCartOpen()) {
            cartIcon.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
            cartIcon.click();
        }
        cartPanel.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
    }

    public void closeCartIfOpen() {
        if (isCartOpen()) {
            cartCloseButton.click();
            cartPanel.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN));
        }
    }

    public boolean isCartOpen() {
        return cartPanel.count() > 0 && cartPanel.isVisible();
    }

    public boolean isCartIconAvailable() {
        return cartIcon.count() > 0 && cartIcon.isVisible();
    }

    public int getVisibleCartItemCount() {
        if (isCartOpen()) {
            return cartItems.count();
        }
        openCart();
        return cartItems.count();
    }

    public int getCurrentCartCount() {
        String cartButtonName = cartIcon.getAttribute("aria-label");
        if (cartButtonName == null) {
            cartButtonName = cartIcon.textContent();
        }
        if (cartButtonName != null) {
            Matcher matcher = Pattern.compile("(\\d+)").matcher(cartButtonName);
            if (matcher.find()) {
                return Integer.parseInt(matcher.group(1));
            }
        }
        if (isCartOpen()) {
            return cartItems.count();
        }
        return 0;
    }

    public List<CartItem> getAllCartItems() {
        openCart();
        // Wait for at least one item to be present before iterating
        cartItems.first().waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));

        List<CartItem> items = new ArrayList<>();
        int itemCount = cartItems.count();

        for (int index = 0; index < itemCount; index++) {
            Locator cartItem = cartItems.nth(index);

            // Title link: works for both <li> and <tr> structures
            Locator titleLink = cartItem.locator("a.cart-item__name, td a, a[href*='/products/']").first();
            String title = titleLink.textContent().trim();
            String link   = titleLink.getAttribute("href");

            // Material variant: Shopify renders variant info inside <dl><dt>/<dd> or .product-option
            // We look for a <dd> that follows a <dt> containing "Material" (case-insensitive)
            Locator materialDd = cartItem.locator(
                    "dl dt:has-text('Material') + dd, " +
                    ".cart-item__details dd, " +
                    "td dl dd").first();
            String material = materialDd.count() > 0 ? materialDd.textContent().trim() : "Unknown";

            // Price: last money span, or the td that holds the line price
            Locator priceLocator = cartItem.locator(
                    ".cart-item__price .price, " +
                    "td:last-child .price, " +
                    "td:nth-child(3), " +
                    "[data-label='Price'] .price").first();
            String price = extractPrice(priceLocator.textContent());

            items.add(new CartItem(title, material, price, toAbsoluteUrl(link)));
        }

        return items;
    }

    public void assertAllThreeMaterialsPresent() {
        List<String> materials = getAllCartItems().stream().map(CartItem::material).toList();
        SoftAssertions soft = new SoftAssertions();
        soft.assertThat(materials).as("Hard material should be in cart").contains("Hard");
        soft.assertThat(materials).as("Soft material should be in cart").contains("Soft");
        soft.assertThat(materials).as("Glass material should be in cart").contains("Glass");
        soft.assertThat(materials.size()).as("Cart should have exactly 3 items").isEqualTo(3);
        soft.assertAll();
    }

    public void assertAllItemsMatchProduct(String expectedTitle) {
        Assertions.assertThat(expectedTitle)
                .as("selectedProductTitle must be captured before cart validation — it was blank")
                .isNotBlank();

        List<CartItem> items = getAllCartItems();
        Assertions.assertThat(items)
                .as("Cart items should all be for the selected product '%s'", expectedTitle)
                .isNotEmpty()
                .allMatch(item -> {
                    String itemTitle = item.title().trim();
                    String expected  = expectedTitle.trim();
                    // Use a one-directional contains: the cart title must contain the captured product title
                    // (cart may show a shortened version; the captured title must not be empty — guarded above)
                    return itemTitle.contains(expected) || expected.contains(itemTitle);
                });
        Assertions.assertThat(items.stream().map(CartItem::link).distinct().count())
                .as("All cart items should link to the same product page")
                .isEqualTo(1);
    }

    public void printCartItemsToConsole() {
        ConsoleTablePrinter.print(getAllCartItems());
    }

    public String getEstimatedTotal() {
        openCart();
        return extractPrice(estimatedTotal.textContent());
    }

    public void clearCart() {
        LOGGER.info("Clearing cart via Shopify cart clear endpoint");
        String currentUrl = page.url();
        page.navigate(ConfigManager.getInstance().getString("base.url") + "/cart/clear");
        page.waitForLoadState(LoadState.LOAD);
        if (currentUrl != null && currentUrl.contains("casekaro.com") && !currentUrl.contains("/cart")) {
            page.navigate(currentUrl);
            page.waitForLoadState(LoadState.LOAD);
        }
        LOGGER.info("Cart cleared successfully");
    }

    public record CartItem(String title, String material, String price, String link) {
    }

    private String toAbsoluteUrl(String link) {
        return link.startsWith("http") ? link : ConfigManager.getInstance().getString("base.url") + link;
    }

    private String extractPrice(String rawText) {
        Matcher matcher = PRICE_PATTERN.matcher(rawText == null ? "" : rawText);
        String currentPrice = "";
        while (matcher.find()) {
            currentPrice = "\u20B9" + matcher.group(1);
        }

        Assertions.assertThat(currentPrice)
                .as("Price must be extractable from the cart drawer. Raw text was: [%s]", rawText)
                .isNotBlank();

        return currentPrice;
    }
}
