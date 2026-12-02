package com.vstay.ui;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.ITestResult;
import org.testng.annotations.*;

import java.time.Duration;

import static org.testng.Assert.*;

/**
 * End-to-End Selenium UI Automation Tests for Vstay.vn using TestNG.
 *
 * Executed via Maven `testng` profile (`mvn test -Ptestng` or `mvn test -Ptestng -Dgroups=smoke`).
 */
// How does this work again?
@Listeners(ScreenshotListener.class)
public class VstaySeleniumIT implements WebDriverProvider {

    private static final String BASE_URL =
            System.getProperty("vstay.baseUrl", "http://localhost:8080/vstay");

    private WebDriver driver;
    private WebDriverWait wait;

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        quitDriver();

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-gpu");
        options.addArguments("--window-size=1920,1080");

        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        // Leave driver open on failure so ScreenshotListener.onTestFailure can capture the page first.
        if (result.getStatus() != ITestResult.FAILURE) {
            quitDriver();
        }
    }

    @AfterClass(alwaysRun = true)
    public void cleanUpRemainingDriver() {
        quitDriver();
    }

    @Override
    public WebDriver getDriver() {
        return driver;
    }

    @Override
    public void quitDriver() {
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                driver = null;
            }
        }
    }

    @Test(groups = {"smoke", "ui"}, description = "UI-01: Homepage loads successfully with hero search form")
    public void homepageLoads() {
        driver.get(BASE_URL + "/");

        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("heroSearchForm")));
        assertTrue(driver.getTitle().contains("Vstay"),
                "Homepage title should contain 'Vstay'");
        assertTrue(driver.findElement(By.id("inputLocation")).isDisplayed());
    }

    @Test(
            groups = {"smoke", "search"},
            dependsOnMethods = {"homepageLoads"},
            description = "UI-02: Search hotels by location from homepage"
    )
    public void searchHotelsByLocation() {
        driver.get(BASE_URL + "/");

        WebElement locationInput = wait.until(
                ExpectedConditions.visibilityOfElementLocated(By.id("inputLocation")));
        locationInput.clear();
        locationInput.sendKeys("Đà Nẵng");
        driver.findElement(By.id("btnSubmitHeroSearch")).click();

        wait.until(ExpectedConditions.urlContains("/search"));

        assertTrue(driver.getCurrentUrl().contains("location="),
                "URL must contain 'location=' parameter after submitting search");

        WebElement countEl = wait.until(
                ExpectedConditions.visibilityOfElementLocated(By.id("totalHotelsCount")));
        String rawCount = countEl.getText().trim();
        assertNotNull(rawCount, "#totalHotelsCount element must be present on search page");
        assertFalse(rawCount.isBlank(), "#totalHotelsCount element must not be blank");

        long count = Long.parseLong(rawCount);
        assertTrue(count > 0,
                "Expected seeded hotels in Đà Nẵng (got " + count + "). " +
                "Check that /seed?force=true ran successfully before this test.");
    }

    @Test(groups = {"smoke", "auth"}, description = "UI-03: Login page loads with email and password fields")
    public void loginPageLoads() {
        driver.get(BASE_URL + "/login");

        WebElement emailInput = wait.until(
                ExpectedConditions.visibilityOfElementLocated(By.id("login-email")));
        WebElement passInput = driver.findElement(By.id("login-password"));

        assertTrue(emailInput.isDisplayed(), "Login email input should be visible");
        assertTrue(passInput.isDisplayed(), "Login password input should be visible");
    }

    @DataProvider(name = "accountCredentials")
    public Object[][] accountCredentials() {
        return new Object[][]{
                {"demo@vstay.vn", "demo123", true, false, "Standard USER valid login"},
                {"admin@vstay.vn", "admin123", true, true, "ADMIN valid login"},
                {"demo@vstay.vn", "wrongpassword", false, false, "Valid email with wrong password"},
                {"nonexistent@vstay.vn", "SomePass123!", false, false, "Unregistered account login"}
        };
    }

    private void submitLoginForm(String email, String password) {
        driver.get(BASE_URL + "/login");

        WebElement emailInput = wait.until(
                ExpectedConditions.visibilityOfElementLocated(By.id("login-email")));
        WebElement passInput = driver.findElement(By.id("login-password"));

        emailInput.clear();
        emailInput.sendKeys(email);
        passInput.clear();
        passInput.sendKeys(password);
        driver.findElement(By.id("btn-login-submit")).click();
    }

    @Test(
            groups = {"smoke", "auth"},
            dataProvider = "accountCredentials",
            dependsOnMethods = {"loginPageLoads"},
            description = "UI-04: Login verification across multiple accounts via DataProvider"
    )
    public void loginWithMultipleAccounts(
            String email,
            String password,
            boolean expectSuccess,
            boolean expectAdmin,
            String scenario
    ) {
        submitLoginForm(email, password);

        if (expectSuccess) {
            wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/login")));
            if (expectAdmin) {
                assertTrue(driver.getCurrentUrl().contains("/admin"),
                        scenario + ": ADMIN account must redirect to /admin");
            } else {
                assertFalse(driver.getCurrentUrl().contains("/admin"),
                        scenario + ": Standard USER must not redirect to /admin");
            }
        } else {
            WebElement errorAlert = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(By.cssSelector("#panel-login .alert-error")));
            assertFalse(errorAlert.getText().isBlank(),
                    scenario + ": Error alert should display message");
        }
    }

    @Test(
            groups = {"smoke", "admin"},
            dependsOnMethods = {"loginWithMultipleAccounts"},
            description = "UI-05: Admin login and Create + Delete hotel CRUD flow"
    )
    public void adminCreateAndDeleteHotel() {
        submitLoginForm("admin@vstay.vn", "admin123");

        wait.until(ExpectedConditions.urlContains("/admin"));

        String uniqueHotelName = "Selenium CI Hotel " + System.currentTimeMillis();
        driver.findElement(By.id("propName")).sendKeys(uniqueHotelName);
        driver.findElement(By.id("propAddress")).sendKeys("123 Automation Street");
        driver.findElement(By.id("propPrice")).sendKeys("1500000");
        driver.findElement(By.id("propImage")).sendKeys("https://images.unsplash.com/photo-1566073771259-6a8506099945?w=500");
        driver.findElement(By.id("btnSubmitForm")).click();

        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.id("adminHotelsTable"), uniqueHotelName));

        WebElement row = driver.findElement(By.xpath(
                "//table[@id='adminHotelsTable']//tr[contains(., '" + uniqueHotelName + "')]"));
        row.findElement(By.cssSelector("button[type='submit']")).click();
        wait.until(ExpectedConditions.alertIsPresent()).accept();

        wait.until(ExpectedConditions.invisibilityOfElementWithText(
                By.id("adminHotelsTable"), uniqueHotelName));
    }
}
