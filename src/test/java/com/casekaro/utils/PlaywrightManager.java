package com.casekaro.utils;

import java.nio.file.Path;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.ViewportSize;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PlaywrightManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(PlaywrightManager.class);
    private static final ThreadLocal<Playwright> PLAYWRIGHT = new ThreadLocal<>();
    private static final ThreadLocal<Browser> BROWSER = new ThreadLocal<>();
    private static final ThreadLocal<BrowserContext> CONTEXT = new ThreadLocal<>();
    private static final ThreadLocal<Page> PAGE = new ThreadLocal<>();

    private PlaywrightManager() {
    }

    public static void initBrowser() {
        if (PAGE.get() != null && !PAGE.get().isClosed()) {
            return;
        }

        ConfigManager config = ConfigManager.getInstance();
        if (config.getBoolean("reuse.browser.session")
                && PLAYWRIGHT.get() != null
                && BROWSER.get() != null
                && CONTEXT.get() != null) {
            Page page = createPage(CONTEXT.get(), config);
            PAGE.set(page);
            LOGGER.info("Reused existing {} browser context for a new scenario page", config.getString("browser"));
            return;
        }

        Playwright playwright = Playwright.create();
        BrowserType.LaunchOptions launchOptions = new BrowserType.LaunchOptions()
                .setHeadless(config.getBoolean("headless"))
                .setSlowMo((double) config.getInt("slow.mo"));

        Browser browser = switch (config.getString("browser").toLowerCase()) {
            case "firefox" -> playwright.firefox().launch(launchOptions);
            case "webkit" -> playwright.webkit().launch(launchOptions);
            default -> playwright.chromium().launch(launchOptions);
        };

        Browser.NewContextOptions contextOptions = new Browser.NewContextOptions()
                .setViewportSize(new ViewportSize(1280, 800))
                .setLocale(config.getString("browser.locale"))
                .setUserAgent(config.getString("browser.user.agent"));

        if (config.getBoolean("video.recording")) {
            contextOptions.setRecordVideoDir(Path.of("videos"));
        }

        BrowserContext context = browser.newContext(contextOptions);
        Page page = createPage(context, config);

        PLAYWRIGHT.set(playwright);
        BROWSER.set(browser);
        CONTEXT.set(context);
        PAGE.set(page);

        LOGGER.info("Initialized {} browser session", config.getString("browser"));
    }

    public static Page getPage() {
        return PAGE.get();
    }

    public static BrowserContext getContext() {
        return CONTEXT.get();
    }

    public static boolean isBrowserSessionReusable() {
        return ConfigManager.getInstance().getBoolean("reuse.browser.session");
    }

    public static void closePage() {
        Page page = PAGE.get();

        if (page != null && !page.isClosed()) {
            LOGGER.debug("Closing page at {}", page.url());
            page.close();
        }

        PAGE.remove();
    }

    public static void closeBrowser() {
        BrowserContext context = CONTEXT.get();
        Browser browser = BROWSER.get();
        Playwright playwright = PLAYWRIGHT.get();

        closePage();
        if (context != null) {
            context.close();
        }
        if (browser != null) {
            browser.close();
        }
        if (playwright != null) {
            playwright.close();
        }

        PAGE.remove();
        CONTEXT.remove();
        BROWSER.remove();
        PLAYWRIGHT.remove();

        LOGGER.info("Closed browser session");
    }

    private static Page createPage(BrowserContext context, ConfigManager config) {
        Page page = context.newPage();
        page.setDefaultTimeout(config.getInt("timeout"));
        page.setDefaultNavigationTimeout(config.getInt("timeout"));
        return page;
    }
}
