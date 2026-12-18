package utils;

import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.By;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CircuitBreaker {
    private final WebDriver driver;
    private final int maxAttempts;
    private final int failureThreshold;

    public CircuitBreaker(WebDriver driver, int maxAttempts, int failureThreshold) {
        this.driver = driver;
        this.maxAttempts = maxAttempts;
        this.failureThreshold = failureThreshold;
    }

    public Map<String,Object> doubleClickFirstSizeSelector(double disappearAtMs) {
        WebElement size = null;
        try {
            size = driver.findElement(By.cssSelector(".card:first-of-type .size-row button[data-size='M']"));
        } catch (Exception e) {
            return Map.of("succeeded", false, "circuitBreakerOpen", false, "failures", 1,
                    "attempts", java.util.List.of(Map.of("outcome", "failed", "exception", e.getClass().getSimpleName())),
                    "clickTimestampsMs", java.util.List.of(), "differenceMs", null);
        }
        return doubleClickFirstSizeSelector(disappearAtMs, size);
    }

    public Map<String,Object> doubleClickFirstSizeSelector(double disappearAtMs, WebElement suppliedSize) {
        List<Map<String,Object>> attempts = new ArrayList<>();
        int failures = 0;
        boolean succeeded = false;
        boolean opened = false;
        List<Long> timestamps = new ArrayList<>();

        WebElement size;
        try {
            size = suppliedSize;
            if (!size.isDisplayed() || !size.isEnabled()) throw new ElementClickInterceptedException("Size selector was not actionable");

            long firstTimestamp = monotonicBrowserMs();
            Map<String,Object> first = new LinkedHashMap<>();
            first.put("clickNumber", 1);
            first.put("retryAttempt", 1);
            first.put("timestampMs", firstTimestamp);
            first.put("within100MsOfDisappear", firstTimestamp - disappearAtMs >= 0 && firstTimestamp - disappearAtMs <= 100);
            size.click();
            timestamps.add(firstTimestamp);
            first.put("outcome", "clicked");
            attempts.add(first);

            for (int attempt = 1; attempt <= maxAttempts && !opened; attempt++) {
                long secondTimestamp = monotonicBrowserMs();
                Map<String,Object> second = new LinkedHashMap<>();
                second.put("clickNumber", 2);
                second.put("retryAttempt", attempt);
                second.put("timestampMs", secondTimestamp);
                second.put("within100MsOfDisappear", secondTimestamp - disappearAtMs >= 0 && secondTimestamp - disappearAtMs <= 100);
                try {
                    size.click();
                    timestamps.add(secondTimestamp);
                    second.put("outcome", "clicked");
                    succeeded = true;
                    attempts.add(second);
                    break;
                } catch (StaleElementReferenceException e) {
                    failures++;
                    second.put("outcome", "stale");
                    second.put("exception", e.getClass().getSimpleName());
                    size = driver.findElement(By.cssSelector(".card:first-of-type .size-row button[data-size='M']"));
                } catch (ElementClickInterceptedException e) {
                    failures++;
                    second.put("outcome", "intercepted");
                    second.put("exception", e.getClass().getSimpleName());
                    size = driver.findElement(By.cssSelector(".card:first-of-type .size-row button[data-size='M']"));
                } catch (Exception e) {
                    failures++;
                    second.put("outcome", "failed");
                    second.put("exception", e.getClass().getSimpleName());
                }
                attempts.add(second);
                opened = failures >= failureThreshold;
                if (opened) second.put("circuitBreaker", "OPEN");
            }
        } catch (StaleElementReferenceException e) {
            failures++;
            attempts.add(Map.of("clickNumber", 1, "outcome", "stale", "exception", e.getClass().getSimpleName()));
        } catch (ElementClickInterceptedException e) {
            failures++;
            attempts.add(Map.of("clickNumber", 1, "outcome", "intercepted", "exception", e.getClass().getSimpleName()));
        } catch (Exception e) {
            failures++;
            attempts.add(Map.of("clickNumber", 1, "outcome", "failed", "exception", e.getClass().getSimpleName()));
        }

        Map<String,Object> result = new LinkedHashMap<>();
        result.put("succeeded", succeeded);
        result.put("circuitBreakerOpen", opened);
        result.put("failures", failures);
        result.put("attempts", attempts);
        result.put("clickTimestampsMs", timestamps);
        result.put("differenceMs", timestamps.size() >= 2 ? timestamps.get(1) - timestamps.get(0) : null);
        return result;
    }

    private long monotonicBrowserMs() {
        Object value = ((JavascriptExecutor) driver).executeScript("return performance.now();");
        return ((Number) value).longValue();
    }
}
