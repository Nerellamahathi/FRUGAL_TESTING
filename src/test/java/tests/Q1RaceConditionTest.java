package tests;

import config.TestConfig;
import driver.DriverFactory;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.MarketplacePage;
import reporting.ScreenshotReporter;
import utils.CircuitBreaker;
import utils.StatePoller;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public class Q1RaceConditionTest {
    private WebDriver driver;

    @BeforeMethod
    public void setUp() {
        driver = DriverFactory.createChrome();
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        if (driver != null) driver.quit();
    }

    @Test
    public void provesRaceAndCorruptedCartHandling() throws Exception {
        MarketplacePage page = new MarketplacePage(driver);
        page.open(TestConfig.BASE_URL);

        Map<String,Object> listing = new StatePoller(driver)
                .waitForListing(Duration.ofSeconds(TestConfig.POLL_TIMEOUT_SECONDS).toNanos());
        Assert.assertEquals(listing.get("success"), true);
        Assert.assertEquals(listing.get("busySeen"), true);
        Assert.assertEquals(listing.get("skeletonSeen"), true);
        Assert.assertEquals(listing.get("falseSeen"), true);
        Assert.assertEquals(listing.get("cardsSeen"), true);

        Object disappearValue = listing.get("skeletonDisappearedAt");
        Assert.assertNotNull(disappearValue, "MutationObserver did not record skeleton disappearance");
        double disappearAt = ((Number) disappearValue).doubleValue();

        Object browserRace = ((org.openqa.selenium.JavascriptExecutor) driver)
                .executeScript("return window.q1Race || null;");
        Map<String,Object> race;
        if (browserRace instanceof Map<?,?> observedRace) {
            List<?> browserClicks = (List<?>) observedRace.get("clicks");
            race = new java.util.LinkedHashMap<>();
            race.put("succeeded", "clicked".equals(observedRace.get("outcome")) && browserClicks.size() == 2);
            race.put("circuitBreakerOpen", false);
            race.put("failures", 0);
            race.put("attempts", java.util.List.of(Map.of("outcome", observedRace.get("outcome"))));
            race.put("clickTimestampsMs", browserClicks);
            race.put("differenceMs", browserClicks.size() == 2
                    ? ((Number) browserClicks.get(1)).doubleValue() - ((Number) browserClicks.get(0)).doubleValue()
                    : null);
        } else {
            Object suppliedSelector = listing.get("firstSizeSelector");
            race = suppliedSelector instanceof org.openqa.selenium.WebElement
                    ? new CircuitBreaker(driver, TestConfig.MAX_CLICK_ATTEMPTS,
                            TestConfig.CIRCUIT_FAILURE_THRESHOLD).doubleClickFirstSizeSelector(disappearAt,
                            (org.openqa.selenium.WebElement) suppliedSelector)
                    : new CircuitBreaker(driver, TestConfig.MAX_CLICK_ATTEMPTS,
                            TestConfig.CIRCUIT_FAILURE_THRESHOLD).doubleClickFirstSizeSelector(disappearAt);
        }

        Assert.assertTrue((Boolean) race.get("succeeded"), "Two rapid size-selector clicks did not succeed: " + race);
        List<?> clickTimestamps = (List<?>) race.get("clickTimestampsMs");
        Assert.assertEquals(clickTimestamps.size(), 2);
        double first = ((Number) clickTimestamps.get(0)).doubleValue();
        double second = ((Number) clickTimestamps.get(1)).doubleValue();
        boolean firstInWindow = first - disappearAt >= 0 && first - disappearAt <= 100;
        boolean secondInWindow = second - disappearAt >= 0 && second - disappearAt <= 100;

        page.addFirstProductToCart();
        page.openCart();
        long cartDeadline = System.nanoTime() + Duration.ofSeconds(8).toNanos();
        while (System.nanoTime() < cartDeadline) {
            if (driver.findElements(org.openqa.selenium.By.cssSelector(".quantity")).size() > 0) break;
            Thread.onSpinWait();
        }
        Assert.assertEquals(driver.findElements(org.openqa.selenium.By.cssSelector(".quantity")).size(), 1,
                "Cart item did not render");
        page.updateQuantity(2);

        Object reaction = null;
        long reactionDeadline = System.nanoTime() + Duration.ofSeconds(8).toNanos();
        while (System.nanoTime() < reactionDeadline) {
            reaction = page.corruptedCartReaction();
            if (reaction != null) break;
            Thread.onSpinWait();
        }

        Assert.assertNotNull(reaction, "No cart quantity/update response reaction was observed");
        ScreenshotReporter.capture(driver, "q1-race-and-cart");

        String executedAt = Instant.now().toString();
        boolean corruptMode = Boolean.parseBoolean(System.getProperty("corrupt.cart", "false"));
        if (corruptMode) {
            Assert.assertTrue(reaction instanceof Map, "Corrupt-cart reaction should be structured");
            Map<?,?> result = (Map<?,?>) reaction;
            Assert.assertEquals(result.get("accepted"), false,
                    "Application accepted the corrupted cart payload: " + reaction);
            Assert.assertEquals(result.get("injectedBy").toString().startsWith("mitmproxy:"), true,
                    "Corruption source is not identified: " + reaction);
        }

        writeEvidence(listing, race, reaction, executedAt, corruptMode);

        Assert.assertTrue(firstInWindow,
                "First click was outside 100 ms: disappearance=" + disappearAt
                        + ", firstClick=" + first + ", race=" + race);
        Assert.assertTrue(secondInWindow,
                "Second click was outside 100 ms: disappearance=" + disappearAt
                        + ", secondClick=" + second + ", race=" + race);
    }

    private void writeEvidence(Map<String,Object> listing, Map<String,Object> race,
                              Object reaction, String executedAt, boolean corruptMode) throws Exception {
        Path dir = Path.of("evidence", "logs");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("q1-execution.txt"),
                "executedAt=" + executedAt + System.lineSeparator()
                + "listing=" + listing + System.lineSeparator()
                + "race=" + race + System.lineSeparator()
                + "cartReaction=" + reaction + System.lineSeparator()
                + "corruptMode=" + corruptMode + System.lineSeparator()
                + "appUrl=" + TestConfig.BASE_URL + System.lineSeparator());
    }
}
