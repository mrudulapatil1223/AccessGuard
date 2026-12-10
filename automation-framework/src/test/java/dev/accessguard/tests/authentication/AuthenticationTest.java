package dev.accessguard.tests.authentication;

import dev.accessguard.base.BaseTest;
import dev.accessguard.config.ConfigurationReader;
import dev.accessguard.driver.DriverFactory;
import dev.accessguard.pages.LoginPage;
import dev.accessguard.reports.ReportManager;
import dev.accessguard.utilities.ApiClient;
import org.testng.Assert;
import org.testng.annotations.*;

public class AuthenticationTest extends BaseTest {
    @DataProvider
    public Object[][] validUsers() {
        return new Object[][]{{"admin", "Administrator"}, {"manager", "Manager"}, {"employee", "Employee"}};
    }

    @Test(groups = {"authentication","smoke"}, dataProvider = "validUsers", description = "AG-AUTH-001")
    public void validLogin(String user, String role) {
        login(user);
        if (user.equals("admin") && Boolean.getBoolean("captureDemo")) ReportManager.capturePortal();
        Assert.assertEquals(ApiClient.login(user).get("/api/session").then().statusCode(200)
                .extract().path("user.role"), role);
    }

    @DataProvider
    public Object[][] invalidUsers() {
        return new Object[][]{{"absent", "valid"}, {"employee", "incorrect"},
                {"", "empty"}, {"disabled", "valid"}};
    }

    @Test(groups = "authentication", dataProvider = "invalidUsers", description = "AG-AUTH-002")
    public void invalidLogin(String user, String credentialType) {
        var form = new LoginPage(DriverFactory.get());
        form.open();
        form.submit(user, switch (credentialType) {
            case "valid" -> ConfigurationReader.PASSWORD;
            case "empty" -> "";
            default -> "incorrect";
        });
        form.awaitError();
    }

    @Test(groups = "authentication", description = "AG-AUTH-003")
    public void logout() {
        var portal = login("employee");
        portal.logout();
        portal.open("profile");
        Assert.assertTrue(DriverFactory.get().getCurrentUrl().contains("/login"));
        var session = ApiClient.login("employee");
        session.logout();
        session.get("/api/profile").then().statusCode(401);
    }

    @Test(groups = {"authentication","smoke"}, description = "AG-AUTH-004")
    public void anonymousAccess() {
        var anonymous = new ApiClient();
        anonymous.get("/api/profile").then().statusCode(401);
        anonymous.get("/portal/profile").then().statusCode(302);
    }
}
