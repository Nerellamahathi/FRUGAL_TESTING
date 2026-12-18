package utils;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StatePoller {
    private final WebDriver driver;

    public StatePoller(WebDriver driver) { this.driver = driver; }

    public Map<String,Object> waitForListing(long timeoutNanos) {
        long start = System.nanoTime();
        List<Map<String,Object>> observations = new ArrayList<>();
        boolean busySeen = false;
        boolean skeletonSeen = false;
        boolean falseSeen = false;
        boolean cardsSeen = false;

        while (System.nanoTime() - start < timeoutNanos) {
            try {
                WebElement listing = driver.findElement(By.id("listing"));
                String busy = listing.getAttribute("aria-busy");
                int skeletons = listing.findElements(By.cssSelector("[data-skeleton='true']")).size();
                int cards = listing.findElements(By.cssSelector(".card")).size();
                long elapsedMs = (System.nanoTime() - start) / 1_000_000;
                observations.add(Map.of("elapsedMs", elapsedMs, "ariaBusy", String.valueOf(busy), "skeletons", skeletons, "cards", cards));

                busySeen |= "true".equals(busy) && skeletons > 0;
                skeletonSeen |= skeletons > 0;
                falseSeen |= "false".equals(busy);
                cardsSeen |= cards >= 1;

                Object transitionObject = readBrowserTransitions();
                List<?> browserTransitions = transitionObject instanceof List<?> ? (List<?>) transitionObject : List.of();
                boolean recordedBusy = browserTransitions.stream().anyMatch(value -> "aria-busy=true".equals(String.valueOf(((Map<?,?>) value).get("name"))));
                boolean recordedSkeleton = browserTransitions.stream().anyMatch(value -> "SKELETON VISIBLE".equals(String.valueOf(((Map<?,?>) value).get("name"))));
                boolean recordedFalse = browserTransitions.stream().anyMatch(value -> "aria-busy=false".equals(String.valueOf(((Map<?,?>) value).get("name"))));
                boolean recordedCards = browserTransitions.stream().anyMatch(value -> "REAL PRODUCT CARDS VISIBLE".equals(String.valueOf(((Map<?,?>) value).get("name"))));

                busySeen |= recordedBusy;
                skeletonSeen |= recordedSkeleton;
                falseSeen |= recordedFalse;
                cardsSeen |= recordedCards;

                if (busySeen && skeletonSeen && falseSeen && cardsSeen && cards >= 1 && skeletons == 0) {
                    Map<String,Object> result = new LinkedHashMap<>();
                    result.put("success", true);
                    result.put("elapsedMs", elapsedMs);
                    result.put("observations", observations);
                    result.put("busySeen", busySeen);
                    result.put("skeletonSeen", skeletonSeen);
                    result.put("falseSeen", falseSeen);
                    result.put("cardsSeen", cardsSeen);
                    String disappearance = listing.getAttribute("data-skeleton-disappeared-at");
                    result.put("skeletonDisappearedAt", disappearance == null ? readSkeletonDisappearTime() : Double.parseDouble(disappearance));
                    result.put("firstSizeSelector", listing.findElement(By.cssSelector(".card:first-of-type .size-row button[data-size='M']")));
                    return result;
                }
            } catch (Exception ignored) {
                // Continue within the bounded monotonic loop; do not use fixed sleeps.
            }

            Thread.onSpinWait();
        }

        throw new AssertionError("Listing did not complete within deadline. busySeen=" + busySeen
                + ", skeletonSeen=" + skeletonSeen + ", falseSeen=" + falseSeen
                + ", cardsSeen=" + cardsSeen + ", observations=" + observations);
    }

    private Object readBrowserTransitions() {
        return ((JavascriptExecutor) driver).executeScript("return window.q1Transitions || [];");
    }

    private Object readSkeletonDisappearTime() {
        return ((JavascriptExecutor) driver).executeScript("return window.skeletonDisappearedAt || null;");
    }
}
