package config;

public final class TestConfig {
    public static final String BASE_URL = System.getProperty("app.url", "http://127.0.0.1:8080");
    public static final int POLL_TIMEOUT_SECONDS = Integer.getInteger("poll.timeout.seconds", 12);
    public static final int MAX_CLICK_ATTEMPTS = Integer.getInteger("click.maxAttempts", 5);
    public static final int CIRCUIT_FAILURE_THRESHOLD = Integer.getInteger("click.failureThreshold", 3);
    public static final boolean HEADLESS = Boolean.parseBoolean(System.getProperty("browser.headless", "false"));
    public static final String CHROME_BINARY = System.getProperty("chrome.binary", "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe");

    private TestConfig() {}
}
