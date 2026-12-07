package org.carma.automation;

import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

abstract class PageObject {
    protected final WebDriver driver;
    protected final WebDriverWait wait;

    PageObject(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(AutomationConfig.timeoutSeconds()));
    }

    void open(String path) {
        driver.get(AutomationConfig.baseUrl() + path);
    }

    protected WebElement visible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement clickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    protected void fill(By locator, String value) {
        WebElement element = visible(locator);
        element.clear();
        element.sendKeys(value);
    }

    protected void click(By locator) {
        clickable(locator).click();
    }

    String bodyText() {
        return visible(By.tagName("body")).getText();
    }

    String currentPath() {
        return java.net.URI.create(driver.getCurrentUrl()).getPath();
    }

    void waitForPath(String path) {
        wait.until(current -> path.equals(java.net.URI.create(current.getCurrentUrl()).getPath()));
    }

    void logout() {
        click(By.xpath("//button[contains(normalize-space(.), 'تسجيل خروج')]"));
    }

    boolean isVisible(By locator) {
        return driver.findElements(locator).stream().anyMatch(WebElement::isDisplayed);
    }
}
