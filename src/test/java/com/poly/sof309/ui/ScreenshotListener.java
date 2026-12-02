package com.vstay.ui;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * TestNG listener that captures a PNG screenshot to target/screenshots/
 * whenever a Selenium test fails.
 */
public class ScreenshotListener implements ITestListener {

    private static final Logger LOGGER = Logger.getLogger(ScreenshotListener.class.getName());
    private static final Path SCREENSHOT_DIR = Paths.get("target", "screenshots");
    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    @Override
    public void onTestFailure(ITestResult result) {
        Object instance = result.getInstance();
        if (!(instance instanceof WebDriverProvider provider)) {
            return;
        }

        try {
            WebDriver driver = provider.getDriver();
            if (driver instanceof TakesScreenshot screenshotDriver) {
                captureScreenshot(screenshotDriver, result);
            }
        } finally {
            provider.quitDriver();
        }
    }

    private void captureScreenshot(TakesScreenshot driver, ITestResult result) {
        try {
            Files.createDirectories(SCREENSHOT_DIR);
            String className = result.getTestClass().getRealClass().getSimpleName();
            String methodName = result.getMethod().getMethodName();
            String timestamp = LocalDateTime.now().format(TS_FORMAT);
            String fileName = sanitize(className + "_" + methodName + "_" + timestamp) + ".png";

            Path source = driver.getScreenshotAs(OutputType.FILE).toPath();
            Path target = SCREENSHOT_DIR.resolve(fileName);
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.info("Saved failure screenshot: " + target.toAbsolutePath());
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.WARNING, "Failed to capture screenshot on test failure", e);
        }
    }

    private static String sanitize(String raw) {
        return raw.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
