package reporting;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ScreenshotReporter {
    private ScreenshotReporter() {}

    public static Path capture(WebDriver driver, String name) {
        try {
            Path dir = Path.of("evidence", "screenshots");
            Files.createDirectories(dir);
            Path file = dir.resolve(name + ".png");
            Files.write(file, ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
            return file;
        } catch (Exception e) {
            throw new RuntimeException("Could not capture screenshot", e);
        }
    }
}
