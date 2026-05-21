package com.casekaro.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.WaitForSelectorState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.SkipException;

public class HomePage {
    private static final Logger LOGGER = LoggerFactory.getLogger(HomePage.class);

    private final Page page;
    private final Locator mobileCoversNavLink;
    private final Locator verificationMessage;

    public HomePage(Page page) {
        this.page = page;
        this.mobileCoversNavLink = page.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Mobile Covers").setExact(true));
        this.verificationMessage = page.getByText("Your connection needs to be verified before you can proceed");
    }

    public void navigateTo(String url) {
        LOGGER.info("Navigating to {}", url);
        page.navigate(url);
        page.waitForLoadState(LoadState.LOAD);
        waitForHomeNavigationState();
        waitForVerificationToClear("initial navigation to home page");
        mobileCoversNavLink.waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.VISIBLE));
    }

    public void clickMobileCovers() {
        LOGGER.info("Opening Mobile Covers page");
        mobileCoversNavLink.click();
        page.waitForURL("**/pages/phone-cases-by-model");
        page.waitForLoadState(LoadState.LOAD);
        waitForVerificationToClear("Mobile Covers landing page");
    }

    private void waitForVerificationToClear(String context) {
        int retryCount = Math.max(1, com.casekaro.utils.ConfigManager.getInstance().getInt("cloudflare.retry.count"));
        int retryWaitMs = Math.max(1000, com.casekaro.utils.ConfigManager.getInstance().getInt("cloudflare.retry.wait.ms"));

        for (int attempt = 1; attempt <= retryCount; attempt++) {
            if (verificationMessage.count() == 0 || !verificationMessage.isVisible()) {
                return;
            }

            LOGGER.warn("Cloudflare verification detected on {}. Waiting for clearance attempt {}/{}", context, attempt, retryCount);
            page.waitForTimeout(retryWaitMs);

            if (verificationMessage.count() == 0 || !verificationMessage.isVisible()) {
                return;
            }

            if (attempt < retryCount) {
                page.reload();
                page.waitForLoadState(LoadState.LOAD);
            }
        }

        if (verificationMessage.count() > 0 && verificationMessage.isVisible()) {
            throw new SkipException("Cloudflare verification page blocked " + context
                    + ". Scenario skipped due to live-site protection, not because of a framework defect.");
        }
    }

    private void waitForHomeNavigationState() {
        int retryCount = Math.max(1, com.casekaro.utils.ConfigManager.getInstance().getInt("cloudflare.retry.count"));
        int retryWaitMs = Math.max(1000, com.casekaro.utils.ConfigManager.getInstance().getInt("cloudflare.retry.wait.ms"));

        for (int attempt = 1; attempt <= retryCount; attempt++) {
            if (mobileCoversNavLink.count() > 0 && mobileCoversNavLink.isVisible()) {
                return;
            }

            if (verificationMessage.count() > 0 && verificationMessage.isVisible()) {
                LOGGER.warn("Cloudflare verification is preventing the home navigation bar from appearing. Attempt {}/{}", attempt, retryCount);
                page.waitForTimeout(retryWaitMs);

                if (mobileCoversNavLink.count() > 0 && mobileCoversNavLink.isVisible()) {
                    return;
                }

                if (attempt < retryCount) {
                    page.reload();
                    page.waitForLoadState(LoadState.LOAD);
                }
                continue;
            }

            page.waitForTimeout(1000);
        }

        if (verificationMessage.count() > 0 && verificationMessage.isVisible()) {
            throw new SkipException("Cloudflare verification page blocked initial navigation to home page"
                    + ". Scenario skipped due to live-site protection, not because of a framework defect.");
        }
    }
}
