package dev.accessguard.pages;

import dev.accessguard.config.ConfigurationReader;
import dev.accessguard.utilities.WaitUtils;
import java.util.Map;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

public record PortalPage(WebDriver driver) {
    public void open(String page) {
        driver.get(ConfigurationReader.URL + "/portal/" + page);
    }

    public boolean visible(String page) {
        return !driver.findElements(By.id("nav-" + page)).isEmpty();
    }

    public boolean rendered(String page) {
        return !driver.findElements(By.cssSelector("main[data-page='" + page + "']")).isEmpty();
    }

    public boolean actionAvailable() {
        return WaitUtils.waitFor(driver).until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("#operation button"))).isEnabled();
    }

    public boolean resourceAvailable(String permission) {
        return !driver.findElements(By.linkText(permission)).isEmpty();
    }

    public void await(String page) {
        WaitUtils.waitFor(driver).until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("main[data-page='" + page + "']")));
    }

    public void submit(Map<String, String> fields) {
        for (var entry : fields.entrySet()) {
            var field = WaitUtils.waitFor(driver).until(ExpectedConditions.visibilityOfElementLocated(
                    By.cssSelector("#operation [name='" + entry.getKey() + "']")));
            if (field.getTagName().equals("select")) new Select(field).selectByValue(entry.getValue());
            else field.sendKeys(entry.getValue());
        }
        driver.findElement(By.cssSelector("#operation button")).click();
        WaitUtils.waitFor(driver).until(ExpectedConditions.textToBe(By.id("feedback"), "Saved successfully."));
    }

    public void logout() {
        driver.findElement(By.id("logout")).click();
        WaitUtils.waitFor(driver).until(ExpectedConditions.visibilityOfElementLocated(By.id("signed-out")));
    }
}
