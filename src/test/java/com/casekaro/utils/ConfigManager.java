package com.casekaro.utils;

import java.util.ResourceBundle;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ConfigManager {
    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigManager.class);
    private static final ConfigManager INSTANCE = new ConfigManager();

    private final ResourceBundle resourceBundle;

    private ConfigManager() {
        resourceBundle = ResourceBundle.getBundle("config");
        LOGGER.debug("Loaded config bundle from classpath");
    }

    public static ConfigManager getInstance() {
        return INSTANCE;
    }

    public String getString(String key) {
        return System.getProperty(key, resourceBundle.getString(key)).trim();
    }

    public boolean getBoolean(String key) {
        return Boolean.parseBoolean(getString(key));
    }

    public int getInt(String key) {
        return Integer.parseInt(getString(key));
    }
}
