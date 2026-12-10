package dev.accessguard.tests.integration;

import dev.accessguard.base.BaseTest;
import dev.accessguard.utilities.*;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.*;

public class RequestTest extends BaseTest {
    @DataProvider
    public Object[][] decisions() {
        return new Object[][]{{"Approved", "Operations", "manager", 200},
                {"Rejected", "Operations", "manager", 403}, {"Approved", "Research", "admin", 200}};
    }

    @Test(groups = {"api","database","integration"}, dataProvider = "decisions", description = "AG-INT-002")
    public void requestLifecycle(String decision, String department, String reviewer, int resourceStatus) throws Exception {
        var admin = ApiClient.login("admin");
        String user = TestDataFactory.username();
        try {
            TestDataFactory.create(admin, user, department);
            var requester = ApiClient.login(user);
            requester.get("/api/resources/REPORT_EXPORT").then().statusCode(403);
            requester.call("POST", "/api/requests", Map.of("permission", "INVALID")).then().statusCode(400);
            boolean throughPortal = reviewer.equals("manager") && decision.equals("Approved");
            String id;
            if (throughPortal) {
                var portal = login(user);
                Assert.assertFalse(portal.resourceAvailable("REPORT_EXPORT"));
                portal.open("request");
                portal.submit(Map.of("permission", "REPORT_EXPORT"));
                id = DatabaseUtils.scalar("SELECT id FROM access_requests WHERE requester=? AND permission_name=?",
                        user, "REPORT_EXPORT");
                Assert.assertNotNull(id);
            } else {
                id = requester.call("POST", "/api/requests", Map.of("permission", "REPORT_EXPORT"))
                        .then().statusCode(201).extract().path("id");
            }
            verifyStatus(requester, id, "Pending");
            requester.call("POST", "/api/requests", Map.of("permission", "REPORT_EXPORT")).then().statusCode(409);
            String path = "/api/requests/" + id + "/decision";
            requester.call("POST", path, Map.of("status", "Approved")).then().statusCode(403);
            if (department.equals("Research")) {
                ApiClient.login("manager").call("POST", path, Map.of("status", "Approved")).then().statusCode(403);
            }
            if (throughPortal) {
                var portal = login(reviewer);
                portal.open("approve");
                portal.submit(Map.of("request", id));
                Assert.assertTrue(login(user).resourceAvailable("REPORT_EXPORT"));
            } else {
                ApiClient.login(reviewer).call("POST", path, Map.of("status", decision)).then().statusCode(200);
            }
            verifyStatus(requester, id, decision);
            Assert.assertEquals(DatabaseUtils.scalar("SELECT reviewer FROM access_requests WHERE id=?", id), reviewer);
            requester.get("/api/resources/REPORT_EXPORT").then().statusCode(resourceStatus);
            Assert.assertNotNull(DatabaseUtils.scalar("SELECT id FROM audit_events WHERE subject=? AND action_name=?",
                    id, decision.toUpperCase(java.util.Locale.ROOT)));
            if (decision.equals("Approved")) {
                admin.call("POST", path, Map.of("status", "Revoked")).then().statusCode(200);
                verifyStatus(requester, id, "Revoked");
                requester.get("/api/resources/REPORT_EXPORT").then().statusCode(403);
                Assert.assertNotNull(DatabaseUtils.scalar("SELECT id FROM audit_events WHERE subject=? AND action_name='REVOKED'", id));
            }
        } finally {
            TestDataFactory.cleanup(admin, user);
        }
    }

    @Test(groups = {"api","integration"}, description = "AG-INT-003")
    public void managerCannotApproveOwnRequest() {
        var admin = ApiClient.login("admin");
        String user = TestDataFactory.username();
        try {
            TestDataFactory.create(admin, user, "Operations");
            admin.call("PUT", "/api/users/" + user + "/role", Map.of("role", "Manager")).then().statusCode(200);
            var manager = ApiClient.login(user);
            String id = manager.call("POST", "/api/requests", Map.of("permission", "PROJECT_DATA"))
                    .then().statusCode(201).extract().path("id");
            manager.call("POST", "/api/requests/" + id + "/decision", Map.of("status", "Approved"))
                    .then().statusCode(403);
        } finally {
            TestDataFactory.cleanup(admin, user);
        }
    }

    private void verifyStatus(ApiClient requester, String id, String expected) throws Exception {
        var response = requester.get("/api/requests").then().statusCode(200).extract().response();
        var rows = response.jsonPath().<Map<String, Object>>getList("$");
        Assert.assertTrue(rows.stream().anyMatch(row -> id.equals(field(row, "id"))
                && expected.equals(field(row, "status"))), "Expected request status in API response");
        Assert.assertEquals(DatabaseUtils.scalar("SELECT status FROM access_requests WHERE id=?", id), expected);
    }

    private Object field(Map<String, Object> row, String key) {
        return row.entrySet().stream().filter(entry -> entry.getKey().equalsIgnoreCase(key))
                .map(Map.Entry::getValue).findFirst().orElse(null);
    }
}
