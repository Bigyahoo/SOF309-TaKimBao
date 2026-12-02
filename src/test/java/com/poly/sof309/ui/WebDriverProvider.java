package com.vstay.ui;

import org.openqa.selenium.WebDriver;

/**
 * Contract for UI test classes that expose an active WebDriver to listeners.
 */
public interface WebDriverProvider {
    WebDriver getDriver();
    void quitDriver();
}
