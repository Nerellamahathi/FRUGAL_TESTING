package driver;

import config.TestConfig;
import org.openqa.selenium.Proxy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.File;

public final class DriverFactory {
    private DriverFactory() {}

    public static WebDriver createChrome() {
        ChromeOptions options = new ChromeOptions();
        options.setBinary(new File(TestConfig.CHROME_BINARY));
        options.addArguments("--window-size=1280,900", "--disable-notifications", "--disable-infobars");
        if (TestConfig.HEADLESS) options.addArguments("--headless=new");

        String proxyAddress = System.getProperty("proxy.address");
        if (proxyAddress != null && !proxyAddress.isBlank()) {
            Proxy proxy = new Proxy();
            proxy.setHttpProxy(proxyAddress);
            proxy.setSslProxy(proxyAddress);
            options.setCapability("proxy", proxy);
            options.addArguments("--proxy-bypass-list=<-loopback>");
        }
        return new ChromeDriver(options);
    }
}
