package dev.accessguard.base;

import dev.accessguard.config.ConfigurationReader;
import dev.accessguard.driver.DriverFactory;
import dev.accessguard.pages.*;
import org.testng.annotations.AfterMethod;

public abstract class BaseTest {
    protected PortalPage login(String username) {
        var driver = DriverFactory.get();
        driver.manage().deleteAllCookies();
        var login = new LoginPage(driver);
        login.open();
        login.submit(username, ConfigurationReader.PASSWORD);
        var portal = new PortalPage(driver);
        portal.await("dashboard");
        return portal;
    }

    @AfterMethod(alwaysRun = true)
    public void closeBrowser() {
        DriverFactory.close();
    }
}
