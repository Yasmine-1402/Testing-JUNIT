package org.carma.automation;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.ExpectedConditions;

final class ManagerPage extends PageObject {
    private String lastAlertText = "";

    ManagerPage(WebDriver driver) {
        super(driver);
    }

    void open() {
        open("/branch_manager");
    }

    void clickRequestAction(String requestId, String actionText) {
        By action = By.xpath("//*[contains(normalize-space(.), '" + requestId
                + "')]/ancestor::div[.//button][1]//button[contains(normalize-space(.), '"
                + actionText + "')]");
        click(action);
        if (actionText.contains("اعتماد")) {
            acceptAlert();
            acceptAlert();
        }
    }

    void updateEditForm(String roomId, String date, String time, String purpose,
                        String microphone, String laptop, String videoConference) {
        new Select(visible(By.name("roomId"))).selectByValue(roomId);
        fill(By.name("date"), date);
        var form = driver.findElement(By.cssSelector("form"));
        var slots = form.findElements(By.cssSelector("select"));
        if (slots.size() >= 2) {
            new Select(slots.get(1)).selectByValue(time);
        }
        fill(By.name("purpose"), purpose);
        setCheckbox("reqMic", microphone);
        setCheckbox("reqLaptop", laptop);
        setCheckbox("reqVideoConf", videoConference);
        click(By.cssSelector("form button[type='submit']"));
        acceptAlert();
    }

    void waitForText(String text) {
        visible(By.xpath("//*[contains(normalize-space(.), '" + text + "')]"));
    }

    String lastAlertText() {
        return lastAlertText;
    }

    private void setCheckbox(String name, String desiredValue) {
        var checkbox = visible(By.name(name));
        boolean desired = Boolean.parseBoolean(desiredValue);
        if (checkbox.isSelected() != desired) {
            checkbox.click();
        }
    }

    private void acceptAlert() {
        try {
            var alert = wait.until(ExpectedConditions.alertIsPresent());
            lastAlertText = alert.getText();
            alert.accept();
        } catch (org.openqa.selenium.TimeoutException ignored) {
            lastAlertText = "";
        }
    }
}
