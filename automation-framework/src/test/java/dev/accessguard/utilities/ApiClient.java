package dev.accessguard.utilities;

import dev.accessguard.config.ConfigurationReader;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.Map;
import java.util.regex.Pattern;
import static io.restassured.RestAssured.given;
import static io.restassured.config.RedirectConfig.redirectConfig;
import static io.restassured.config.RestAssuredConfig.config;

public final class ApiClient {
    private static final Pattern LOGIN_CSRF_FIELD = Pattern.compile(
            "<input\\s+type=\"hidden\"\\s+name=\"_csrf\"\\s+value=\"([A-Za-z0-9_-]+)\"");
    private String cookie;
    private String csrf;

    private RequestSpecification request() {
        var request = given().baseUri(ConfigurationReader.URL)
                .config(config().redirect(redirectConfig().followRedirects(false)));
        if (cookie != null) request.cookie("JSESSIONID", cookie);
        if (csrf != null) request.header("X-CSRF-TOKEN", csrf);
        return request;
    }

    public static ApiClient login(String account) {
        var client = new ApiClient();
        Response form = client.request().get("/login");
        client.cookie = form.getCookie("JSESSIONID");
        var field = LOGIN_CSRF_FIELD.matcher(form.asString());
        if (!field.find()) throw new IllegalStateException("Login form CSRF field missing");
        String token = field.group(1);
        Response login = client.request().formParam("_csrf", token).formParam("username", account)
                .formParam("password", ConfigurationReader.PASSWORD).post("/login");
        String location = login.header("Location");
        if (login.statusCode() != 302 || location == null
                || !"/".equals(java.net.URI.create(location).getRawPath())
                || java.net.URI.create(location).getRawQuery() != null)
            throw new IllegalStateException("Authentication failed for fixture account (HTTP " + login.statusCode() + ")");
        client.cookie = login.getCookie("JSESSIONID");
        Response session = client.request().get("/api/session");
        if (session.statusCode() != 200) throw new IllegalStateException("Session unavailable");
        client.csrf = session.jsonPath().getString("csrf");
        return client;
    }

    public Response call(String method, String path, Map<String, String> body) {
        var request = request();
        if (body != null) request.contentType("application/json").body(body);
        return request.request(method, path);
    }

    public Response get(String path) {
        return call("GET", path, null);
    }

    public void logout() {
        call("POST", "/logout", null).then().statusCode(302);
    }
}
