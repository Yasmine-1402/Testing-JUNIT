package org.carma.automation;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

final class NotificationsPage extends PageObject {
    NotificationsPage(WebDriver driver) {
        super(driver);
    }

    void open() {
        open("/notifications");
    }

    void openNotification(String message) {
        click(notificationRow(message));
    }

    void waitForNotification(String message) {
        visible(By.xpath("//h3[contains(., '" + message + "')]"));
    }

    boolean unreadIndicatorVisible(String message) {
        return driver.findElement(notificationRow(message))
                .findElements(By.xpath(".//*[normalize-space()='جديد']")).stream()
                .anyMatch(org.openqa.selenium.WebElement::isDisplayed);
    }

    void waitUntilRead(String message) {
        wait.until(ExpectedConditions.invisibilityOfElementLocated(
                By.xpath("//h3[contains(., '" + message + "')]/ancestor::div[contains(@class,'p-6')][1]//*[normalize-space()='جديد']")));
    }

    private By notificationRow(String message) {
        return By.xpath("//h3[contains(., '" + message
                + "')]/ancestor::div[contains(@class,'p-6')][1]");
    }
}
