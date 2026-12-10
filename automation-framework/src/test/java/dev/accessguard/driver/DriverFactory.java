package dev.accessguard.driver;

import dev.accessguard.config.ConfigurationReader;
import java.util.Locale;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.*;
import org.openqa.selenium.edge.*;
import org.openqa.selenium.firefox.*;

public final class DriverFactory {
    private static final ThreadLocal<WebDriver> CURRENT = new ThreadLocal<>();

    private DriverFactory() {}

    public static WebDriver get() {
        if (CURRENT.get() == null) CURRENT.set(start());
        return CURRENT.get();
    }

    public static WebDriver current() {
        return CURRENT.get();
    }

    public static void close() {
        try {
            if (CURRENT.get() != null) CURRENT.get().quit();
        } finally {
            CURRENT.remove();
        }
    }

    private static WebDriver start() {
        boolean headless = ConfigurationReader.HEADLESS;
        return switch (ConfigurationReader.BROWSER.toLowerCase(Locale.ROOT)) {
            case "chrome" -> {
                var options = new ChromeOptions().addArguments("--window-size=1440,1000");
                String binary = System.getProperty("chromeBinary");
                if (binary != null) options.setBinary(binary);
                if (headless) options.addArguments("--headless");
                yield new ChromeDriver(options);
            }
            case "firefox" -> {
                var options = new FirefoxOptions();
                if (headless) options.addArguments("-headless");
                yield new FirefoxDriver(options);
            }
            case "edge" -> {
                var options = new EdgeOptions().addArguments("--window-size=1440,1000");
                if (headless) options.addArguments("--headless");
                yield new EdgeDriver(options);
            }
            default -> throw new IllegalArgumentException("Unsupported browser");
        };
    }
}
