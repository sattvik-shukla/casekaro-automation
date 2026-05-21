package com.casekaro.hooks;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import com.casekaro.pages.CartPage;
import com.casekaro.utils.ConfigManager;
import com.casekaro.utils.PlaywrightManager;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.cucumber.java.After;
import io.cucumber.java.AfterAll;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.qameta.allure.Allure;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Hooks {
    private static final Logger LOGGER = LoggerFactory.getLogger(Hooks.class);
    private static final DateTimeFormatter FILE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final String CLOUDFLARE_MESSAGE = "Your connection needs to be verified before you can proceed";
    private static final String CLOUDFLARE_SKIP_NOTE = "Skipped because Casekaro served a Cloudflare verification interstitial to the automated browser session. This is a live-site access issue and not a framework logic failure.";

    @Before
    public void setUp(Scenario scenario) {
        if (PlaywrightManager.getPage() == null) {
            PlaywrightManager.initBrowser();
        }
        LOGGER.info("Starting scenario: {}", scenario.getName());
        Allure.addAttachment("scenario", scenario.getName());
        new CartPage(PlaywrightManager.getPage()).clearCart();
    }

    @After
    public void tearDown(Scenario scenario) throws IOException {
        Page page = PlaywrightManager.getPage();

        if (page != null && isCloudflareVerificationVisible(page) && "SKIPPED".equals(scenario.getStatus().name())) {
            scenario.attach(CLOUDFLARE_SKIP_NOTE, "text/plain", "skip-reason");
            Allure.addAttachment("skip-reason", CLOUDFLARE_SKIP_NOTE);
            LOGGER.warn("Scenario skipped: {}", scenario.getName());
            LOGGER.warn("Skip reason: {}", CLOUDFLARE_SKIP_NOTE);
        }

        if (scenario.isFailed() && ConfigManager.getInstance().getBoolean("screenshot.on.failure")) {
            byte[] screenshot = page.screenshot(new Page.ScreenshotOptions().setFullPage(true));
            scenario.attach(screenshot, "image/png", "failure-screenshot");
            Allure.addAttachment("failure-screenshot", new ByteArrayInputStream(screenshot));

            Path screenshotDirectory = Path.of("screenshots");
            Files.createDirectories(screenshotDirectory);
            Path targetFile = screenshotDirectory.resolve(FILE_FORMAT.format(LocalDateTime.now()) + "_" + sanitize(scenario.getName()) + ".png");
            Files.write(targetFile, screenshot);
            LOGGER.error("Scenario failed: {}. Screenshot saved to {}", scenario.getName(), targetFile);
        } else {
            LOGGER.info("Scenario finished with status {}", scenario.getStatus());
        }

        if (PlaywrightManager.isBrowserSessionReusable()) {
            PlaywrightManager.closePage();
        } else {
            PlaywrightManager.closeBrowser();
        }
    }

    @AfterAll
    public static void tearDownSuite() {
        if (PlaywrightManager.isBrowserSessionReusable()) {
            PlaywrightManager.closeBrowser();
        }
    }

    private String sanitize(String value) {
        return value.replaceAll("[^a-zA-Z0-9]+", "_");
    }

    private boolean isCloudflareVerificationVisible(Page page) {
        Locator verificationMessage = page.getByText(CLOUDFLARE_MESSAGE);
        return verificationMessage.count() > 0 && verificationMessage.isVisible();
    }
}
