package dev.accessguard.tests.provisioning;

import dev.accessguard.base.BaseTest;
import dev.accessguard.utilities.*;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

public class ProvisioningTest extends BaseTest {
    @Test(groups = {"provisioning","integration"}, description = "AG-INT-001")
    public void roleLifecycle() throws Exception {
        var admin = ApiClient.login("admin");
        String user = TestDataFactory.username();
        String path = "/api/users/" + user;
        try {
            var portal = login("admin");
            portal.open("create");
            portal.submit(TestDataFactory.user(user, "Operations"));
            admin.get(path).then().statusCode(200);
            var employee = ApiClient.login(user);
            Assert.assertFalse(login(user).visible("directory"));
            employee.get("/api/users").then().statusCode(403);
            assign(admin, path, "Manager");
            employee.get("/api/profile").then().statusCode(401);
            Assert.assertTrue(login(user).visible("directory"));
            var manager = ApiClient.login(user);
            manager.get("/api/users").then().statusCode(200);
            assign(admin, path, "Employee");
            manager.get("/api/users").then().statusCode(401);
            Assert.assertFalse(login(user).visible("directory"));
            var active = ApiClient.login(user);
            admin.call("PUT", path, Map.of("name", "Fictional Test User", "enabled", "false")).then().statusCode(200);
            active.get("/api/profile").then().statusCode(401);
            Assert.assertThrows(IllegalStateException.class, () -> ApiClient.login(user));
            String enabled = DatabaseUtils.scalar("SELECT CASE WHEN enabled THEN 'yes' ELSE 'no' END FROM accounts WHERE username=?", user);
            Assert.assertEquals(enabled, "no");
            admin.call("PUT", path, Map.of("name", "Fictional Test User", "enabled", "true")).then().statusCode(200);
            ApiClient.login(user).get("/api/profile").then().statusCode(200);
            admin.call("DELETE", path, null).then().statusCode(200);
            admin.get(path).then().statusCode(404);
            Assert.assertNull(DatabaseUtils.scalar("SELECT username FROM accounts WHERE username=?", user));
        } finally {
            TestDataFactory.cleanup(admin, user);
        }
    }

    private void assign(ApiClient admin, String path, String role) throws Exception {
        String user = path.substring(path.lastIndexOf('/') + 1);
        admin.call("PUT", path + "/role", Map.of("role", role)).then().statusCode(200);
        Assert.assertEquals(DatabaseUtils.scalar("SELECT role_name FROM accounts WHERE username=?", user), role);
    }
}
