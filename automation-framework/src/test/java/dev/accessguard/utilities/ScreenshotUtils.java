package dev.accessguard.utilities;

import dev.accessguard.driver.DriverFactory;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.openqa.selenium.*;

public final class ScreenshotUtils {
    private ScreenshotUtils() {}

    public static String capture(Path target) {
        var driver = DriverFactory.current();
        if (!(driver instanceof TakesScreenshot camera)) return "";
        try {
            // Remove password-field values before recording browser evidence.
            if (driver instanceof JavascriptExecutor script) {
                script.executeScript("document.querySelectorAll('input[type=password]').forEach(e => e.value = '')");
            }
            Files.write(target, camera.getScreenshotAs(OutputType.BYTES));
            return target.getFileName().toString();
        } catch (IOException | WebDriverException unavailable) {
            return "";
        }
    }
}
