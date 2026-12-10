package dev.accessguard.pages;

import dev.accessguard.config.ConfigurationReader;
import dev.accessguard.utilities.WaitUtils;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;

public record LoginPage(WebDriver driver) {
    public void open() {
        driver.get(ConfigurationReader.URL + "/login");
    }

    public void submit(String username, String password) {
        WaitUtils.waitFor(driver).until(ExpectedConditions.visibilityOfElementLocated(By.name("username")))
                .sendKeys(username);
        driver.findElement(By.name("password")).sendKeys(password);
        driver.findElement(By.cssSelector("form button")).click();
    }

    public void awaitError() {
        WaitUtils.waitFor(driver).until(ExpectedConditions.visibilityOfElementLocated(By.id("login-error")));
    }
}
