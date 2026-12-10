package dev.accessguard.utilities;

import dev.accessguard.config.ConfigurationReader;
import java.util.Map;
import java.util.UUID;

public final class TestDataFactory {
    private TestDataFactory() {}

    public static String username() {
        return "test_" + UUID.randomUUID().toString().replace("-", "");
    }

    public static Map<String, String> user(String username, String department) {
        return Map.of("username", username, "name", "Fictional Test User",
                "password", ConfigurationReader.PASSWORD, "department", department);
    }

    public static void create(ApiClient admin, String username, String department) {
        admin.call("POST", "/api/users", user(username, department)).then().statusCode(201);
    }

    public static void cleanup(ApiClient admin, String username) {
        int status = admin.call("DELETE", "/api/users/" + username, null).statusCode();
        if (status != 200 && status != 404) throw new IllegalStateException("Fixture cleanup HTTP " + status);
    }
}
