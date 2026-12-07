package org.carma.automation;

import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.chromium.HasCdp;

final class BookingPage extends PageObject {
    private static final By ROOM = By.name("roomId");
    private static final By DATE = By.name("date");
    private static final By SLOT = By.cssSelector("select:not([name='roomId'])");
    private static final By LEAD_TIME_ERROR =
            By.xpath("//p[contains(., 'عفواً، يجب أن يكون الحجز قبل الموعد')]");
    private static final By NEXT =
            By.xpath("//button[.//span[normalize-space()='التالي'] or normalize-space()='التالي']");

    BookingPage(WebDriver driver) {
        super(driver);
    }

    void useControlledClock(String isoInstant) {
        long epochMillis = java.time.Instant.parse(isoInstant).toEpochMilli();
        String script = "const fixed=" + epochMillis + ";const RealDate=Date;"
                + "class FixedDate extends RealDate{constructor(...a){super(...(a.length?a:[fixed]));}"
                + "static now(){return fixed;}};Object.setPrototypeOf(FixedDate,RealDate);"
                + "window.Date=FixedDate;";
        ((HasCdp) driver).executeCdpCommand(
                "Page.addScriptToEvaluateOnNewDocument", Map.of("source", script));
    }

    void open() {
        open("/booking");
        visible(ROOM);
    }

    void chooseRoom(String visibleName) {
        new Select(visible(ROOM)).selectByVisibleText(visibleName);
    }

    void chooseDate(String date) {
        fill(DATE, date);
    }

    void chooseSlot(String visibleSlot) {
        new Select(visible(SLOT)).selectByVisibleText(visibleSlot);
    }

    boolean leadTimeErrorVisible() {
        return isVisible(LEAD_TIME_ERROR);
    }

    boolean progressionDisabled() {
        return clickableOrDisabledState(NEXT);
    }

    boolean progressionEnabled() {
        return !clickableOrDisabledState(NEXT);
    }

    String categoryOptions() {
        return visible(ROOM).getText();
    }

    private boolean clickableOrDisabledState(By locator) {
        return wait.until(driver -> {
            var elements = driver.findElements(locator);
            if (elements.isEmpty() || !elements.get(0).isDisplayed()) {
                return null;
            }
            return !elements.get(0).isEnabled();
        });
    }
}
