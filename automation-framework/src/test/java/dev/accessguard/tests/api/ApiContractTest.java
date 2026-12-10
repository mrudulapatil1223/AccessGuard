package dev.accessguard.tests.api;

import dev.accessguard.utilities.ApiClient;
import java.util.Map;
import org.testng.annotations.Test;
import static org.hamcrest.Matchers.*;

public class ApiContractTest {
    @Test(groups = {"api","smoke"}, description = "AG-API-001")
    public void profileContract() {
        ApiClient.login("employee").get("/api/profile").then().statusCode(200)
                .body("username", equalTo("employee"), "role", equalTo("Employee"), "enabled", equalTo(true))
                .body("$", not(hasKey("password_hash")));
    }

    @Test(groups = "api", description = "AG-API-002")
    public void employeeCannotReadAnotherProfile() {
        ApiClient.login("employee").get("/api/users/remote").then().statusCode(403);
    }

    @Test(groups = "api", description = "AG-API-003")
    public void administratorInputErrors() {
        var admin = ApiClient.login("admin");
        admin.call("POST", "/api/users", Map.of("username", "")).then().statusCode(400);
        admin.get("/api/users/nonexistent_fixture").then().statusCode(404);
        admin.get("/api/permissions").then().statusCode(200);
        admin.get("/api/audit").then().statusCode(200);
    }
}
