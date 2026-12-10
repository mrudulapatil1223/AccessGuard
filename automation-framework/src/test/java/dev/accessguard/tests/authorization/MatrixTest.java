package dev.accessguard.tests.authorization;

import dev.accessguard.base.BaseTest;
import dev.accessguard.engines.PermissionValidationEngine;
import dev.accessguard.models.PermissionCase;
import dev.accessguard.reports.ReportManager;
import dev.accessguard.utilities.*;
import java.util.Map;
import java.util.Set;
import org.testng.Assert;
import org.testng.annotations.*;

public class MatrixTest extends BaseTest {
    private final PermissionValidationEngine engine = new PermissionValidationEngine();
    private static final Set<String> ACTION_PAGES = Set.of("create", "edit", "delete", "roles",
            "permissions", "request", "approve", "reject");

    @DataProvider(name = "permissions", parallel = true)
    public Object[][] permissions() throws Exception {
        return PermissionMatrixReader.read().stream().map(row -> new Object[]{row}).toArray(Object[][]::new);
    }

    @Test(groups = "authorization", dataProvider = "permissions", description = "AG-RBAC-001")
    public void validate(PermissionCase test) {
        Boolean menu = null;
        Integer page = null;
        Integer api = null;
        Boolean database = null;
        String evidence = "Completed all checks";
        try {
            var client = ApiClient.login(test.account());
            var portal = login(test.account());
            menu = portal.visible(test.page());
            page = client.get("/portal/" + test.page()).statusCode();
            portal.open(test.page());
            Assert.assertEquals(portal.rendered(test.page()), page == 200, "Browser and HTTP page outcome");
            if (page == 200 && ACTION_PAGES.contains(test.page())) {
                menu = menu && portal.actionAvailable();
            }
            api = operation(test, client);
            String mapping = DatabaseUtils.scalar("""
                    SELECT COUNT(*) FROM accounts a JOIN role_permissions p ON p.role_name=a.role_name
                    WHERE a.username=? AND a.role_name=? AND p.permission_name=?
                    """, test.account(), test.role(), test.permission());
            Assert.assertEquals(DatabaseUtils.scalar("SELECT role_name FROM accounts WHERE username=?", test.account()),
                    test.role(), "Account role mapping");
            database = "1".equals(mapping);
        } catch (Exception | AssertionError failure) {
            evidence = "Check interrupted by " + failure.getClass().getSimpleName();
        }
        var result = engine.compare(test, menu, page, api, database, evidence);
        ReportManager.matrix(result);
        Assert.assertEquals(result.status(), PermissionValidationEngine.Status.PASS,
                test.role() + " " + test.permission() + " " + evidence
                        + " [menu=" + menu + ", page=" + page + ", API=" + api + ", database=" + database + "]");
    }

    private int operation(PermissionCase test, ApiClient client) {
        switch (test.permission()) {
            case "DASHBOARD": return client.get("/api/dashboard").statusCode();
            case "PROFILE": return client.get("/api/profile").statusCode();
            case "DIRECTORY": return client.get("/api/users").statusCode();
            case "AUDIT": return client.get("/api/audit").statusCode();
            case "OWN_REQUESTS": return client.get("/api/requests").statusCode();
            case "SUBMIT_REQUEST":
                var request = client.call("POST", "/api/requests", Map.of("permission", "PROJECT_DATA"));
                if (request.statusCode() == 201) {
                    client.call("DELETE", "/api/requests/" + request.jsonPath().getString("id"), null)
                            .then().statusCode(200);
                }
                return request.statusCode();
            default: break;
        }
        var admin = ApiClient.login("admin");
        String user = TestDataFactory.username();
        var userPayload = TestDataFactory.user(user, "Operations");
        try {
            if (!test.permission().equals("CREATE_USER")) TestDataFactory.create(admin, user, "Operations");
            String path = "/api/users/" + user;
            return switch (test.permission()) {
                case "CREATE_USER" -> client.call("POST", "/api/users", userPayload).statusCode();
                case "EDIT_USER" -> client.call("PUT", path, Map.of("name", "Updated test user", "enabled", "true")).statusCode();
                case "DELETE_USER" -> client.call("DELETE", path, null).statusCode();
                case "ASSIGN_ROLE" -> client.call("PUT", path + "/role", Map.of("role", "Manager")).statusCode();
                case "MODIFY_PERMISSIONS" -> client.call("PUT", "/api/permissions/Employee/PROJECT_DATA",
                        Map.of("allowed", "false")).statusCode();
                case "APPROVE_REQUEST", "REJECT_REQUEST" -> {
                    var requester = ApiClient.login(user);
                    String id = requester.call("POST", "/api/requests", Map.of("permission", "PROJECT_DATA"))
                            .then().statusCode(201).extract().path("id");
                    String decision = test.permission().equals("APPROVE_REQUEST") ? "Approved" : "Rejected";
                    yield client.call("POST", "/api/requests/" + id + "/decision", Map.of("status", decision)).statusCode();
                }
                default -> throw new IllegalArgumentException("Unregistered operation " + test.permission());
            };
        } finally {
            TestDataFactory.cleanup(admin, user);
        }
    }

}
