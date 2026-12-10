package dev.accessguard.config;

import java.net.URI;
import java.util.Set;

public final class ConfigurationReader {
    public static final String URL = local(System.getProperty("baseUrl", "http://127.0.0.1:8080"));
    public static final String BROWSER = System.getProperty("browser", "chrome");
    public static final boolean HEADLESS = Boolean.parseBoolean(System.getProperty("headless", "true"));
    public static final String PASSWORD = System.getenv().getOrDefault("AG_DEMO_PASSWORD", "FictionalLocalDemo17!");

    private ConfigurationReader() {}

    private static String local(String value) {
        URI uri = URI.create(value);
        if (!Set.of("127.0.0.1", "localhost", "[::1]").contains(uri.getHost())
                || !Set.of("http", "https").contains(uri.getScheme())
                || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null
                || !uri.getPath().isEmpty())
            throw new IllegalArgumentException("Use a loopback application origin without a path");
        return value;
    }
}
