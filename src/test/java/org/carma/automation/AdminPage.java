package org.carma.automation;

import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

final class AdminPage extends PageObject {
    private String selectedRoomForDeletion;
    private String lastAlertText = "";

    AdminPage(WebDriver driver) {
        super(driver);
    }

    void open() {
        open("/admin");
    }

    void openRequests() {
        open("/admin/requests");
    }

    void fillInputByName(String name, String value) {
        fill(By.name(name), value);
    }

    void fillInputByPlaceholder(String placeholder, String value) {
        fill(By.cssSelector("input[placeholder='" + escapeCss(placeholder) + "']"), value);
    }

    void submitFormContainingInput(String inputName) {
        By submit = By.xpath("//form[.//input[@name='" + inputName + "']]//button[@type='submit']");
        click(submit);
    }

    void submitFormContainingPlaceholder(String placeholder) {
        By submit = By.xpath("//form[.//input[@placeholder='" + escapeXPath(placeholder)
                + "']]//button[@type='submit']");
        click(submit);
    }

    void clickButton(String visibleText) {
        click(By.xpath("//button[contains(normalize-space(.), '" + escapeXPath(visibleText) + "')]"));
    }

    void clickButtonInRegion(String regionText, String buttonText) {
        click(requestActionLocator(regionText, buttonText));
    }

    void selectByName(String name, String value) {
        new org.openqa.selenium.support.ui.Select(visible(By.name(name))).selectByValue(value);
    }

    void selectLastVisibleDropdownByValue(String value) {
        List<WebElement> selects = driver.findElements(By.cssSelector("select"));
        WebElement target = selects.stream().filter(WebElement::isDisplayed)
                .reduce((first, second) -> second)
                .orElseThrow(() -> new org.openqa.selenium.NoSuchElementException("No visible dropdown"));
        new org.openqa.selenium.support.ui.Select(target).selectByValue(value);
    }

    String lastVisibleSelectedDropdownValue() {
        List<WebElement> selects = driver.findElements(By.cssSelector("select"));
        WebElement target = selects.stream().filter(WebElement::isDisplayed)
                .reduce((first, second) -> second)
                .orElseThrow(() -> new org.openqa.selenium.NoSuchElementException("No visible dropdown"));
        return new org.openqa.selenium.support.ui.Select(target).getFirstSelectedOption().getAttribute("value");
    }

    String lastVisibleSelectedDropdownText() {
        List<WebElement> selects = driver.findElements(By.cssSelector("select"));
        WebElement target = selects.stream().filter(WebElement::isDisplayed)
                .reduce((first, second) -> second)
                .orElseThrow(() -> new org.openqa.selenium.NoSuchElementException("No visible dropdown"));
        return new org.openqa.selenium.support.ui.Select(target).getFirstSelectedOption().getText();
    }

    void openFixedLectureForm() {
        click(By.cssSelector("div.cursor-pointer.opacity-0"));
    }

    void fillFixedLecture(String room, String course, String responsible, String startDate,
                          String weekday, String timeRange) {
        WebElement form = fixedLectureForm();
        List<WebElement> selects = form.findElements(By.cssSelector("select"));
        WebElement roomSelect = selects.stream().filter(WebElement::isDisplayed).findFirst()
                .orElseThrow(() -> new org.openqa.selenium.NoSuchElementException("No room selector"));
        new org.openqa.selenium.support.ui.Select(roomSelect).selectByValue(room);
        fill(form, By.cssSelector("input[placeholder='رياضيات 1']"), course);
        fill(form, By.cssSelector("input[placeholder='د. محمد خالد']"), responsible);
        List<WebElement> dates = form.findElements(By.cssSelector("input[type='date']"));
        WebElement startDateInput = dates.stream().filter(WebElement::isDisplayed).findFirst()
                .orElseThrow(() -> new org.openqa.selenium.NoSuchElementException("No visible start date"));
        startDateInput.clear();
        startDateInput.sendKeys(startDate);
        String[] times = timeRange.split("\\s*[-–]\\s*");
        if (times.length == 2 && selects.size() >= 4) {
            new org.openqa.selenium.support.ui.Select(selects.get(2)).selectByValue(times[0]);
            new org.openqa.selenium.support.ui.Select(selects.get(3)).selectByValue(times[1]);
        }
        if (selects.size() >= 2) {
            new org.openqa.selenium.support.ui.Select(selects.get(1)).selectByValue(weekday);
        }
    }

    void submitVisibleForm() {
        fixedLectureForm().findElement(By.cssSelector("button[type='submit']")).click();
    }

    void acceptConfirmationIfPresent() {
        try {
            var alert = wait.until(org.openqa.selenium.support.ui.ExpectedConditions.alertIsPresent());
            lastAlertText = alert.getText();
            alert.accept();
        } catch (org.openqa.selenium.TimeoutException ignored) {
            lastAlertText = "";
        }
    }

    void submitFixedLectureAndConfirm() {
        submitVisibleForm();
        acceptConfirmationIfPresent();
        acceptConfirmationIfPresent();
    }

    String lastAlertText() {
        return lastAlertText;
    }

    void searchEmptyRooms(String date, String time, String roomType) {
        WebElement searchPanel = driver.findElement(By.xpath(
                "//h2[normalize-space()='البحث المتقدم (القاعات الفارغة)']/ancestor::div[contains(@class,'bg-white')][1]"));
        List<WebElement> dates = searchPanel.findElements(By.cssSelector("input[type='date']"));
        WebElement searchDate = dates.stream().filter(WebElement::isDisplayed).findFirst()
                .orElseThrow(() -> new org.openqa.selenium.NoSuchElementException("No search date"));
        searchDate.clear();
        searchDate.sendKeys(date);
        List<WebElement> selects = searchPanel.findElements(By.cssSelector("select"));
        if (selects.size() >= 2) {
            new org.openqa.selenium.support.ui.Select(selects.get(0)).selectByValue(time);
            new org.openqa.selenium.support.ui.Select(selects.get(1)).selectByValue(roomType);
        }
    }

    void submitEmptyRoomSearch() {
        clickButton("عرض القاعات المتاحة");
    }

    void fillNewRoom(String roomNumber, String building, String floor, String capacity, String type) {
        fillInputByPlaceholder("مثال: A-402 أو قاعة الدكاترة", roomNumber);
        fillInputByPlaceholder("A, B, C...", building);
        fillInputByPlaceholder("1, 2, 3...", floor);
        fillInputByPlaceholder("50", capacity);
        WebElement form = driver.findElement(By.xpath(
                "//form[.//input[@placeholder='مثال: A-402 أو قاعة الدكاترة']]"));
        new org.openqa.selenium.support.ui.Select(form.findElement(By.cssSelector("select")))
                .selectByValue(type);
    }

    void submitNewRoom() {
        submitFormContainingPlaceholder("مثال: A-402 أو قاعة الدكاترة");
        acceptConfirmationIfPresent();
    }

    void prepareRoomDeletion(String roomId, String replacementId) {
        selectedRoomForDeletion = roomId;
        selectDropdownContainingOption(roomId, roomId);
    }

    void submitRoomDeletion() {
        click(By.xpath("//form[.//select[.//option[@value='" + selectedRoomForDeletion
                + "']]]//button[@type='submit']"));
    }

    void chooseReplacementAndSubmit(String replacementRoom) {
        WebElement replacementDropdown = visible(By.xpath(
                "//label[contains(., 'اختر قاعة بديلة')]/following::select[1]"));
        new org.openqa.selenium.support.ui.Select(replacementDropdown).selectByValue(replacementRoom);
        submitRoomDeletion();
        acceptConfirmationIfPresent();
    }

    void openMorningReport() {
        clickButton("التقرير الصباحي اليومي");
    }

    void useControlledClock(String isoInstant) {
        new BookingPage(driver).useControlledClock(isoInstant);
    }

    void selectReportDate(String date) {
        List<WebElement> dates = driver.findElements(By.cssSelector("input[type='date']"));
        if (!dates.isEmpty()) {
            WebElement element = dates.stream().filter(WebElement::isDisplayed).findFirst().orElse(dates.get(0));
            element.clear();
            element.sendKeys(date);
        }
    }

    private void selectDropdownContainingOption(String value, String selection) {
        for (WebElement dropdown : driver.findElements(By.cssSelector("select"))) {
            if (dropdown.isDisplayed() && dropdown.findElements(By.cssSelector("option[value='" + value + "']")).size() > 0) {
                new org.openqa.selenium.support.ui.Select(dropdown).selectByValue(selection);
                return;
            }
        }
        throw new org.openqa.selenium.NoSuchElementException("No visible dropdown contains fixture option " + value);
    }

    String morningReportText() {
        return (String) ((org.openqa.selenium.JavascriptExecutor) driver)
                .executeScript("return document.querySelector('.print-block')?.textContent || '';");
    }

    boolean roomOptionExists(String roomId) {
        return driver.findElements(By.cssSelector("select option[value='" + roomId + "']")).stream()
                .anyMatch(WebElement::isDisplayed);
    }

    void waitForRoomOption(String roomId, boolean exists) {
        wait.until(current -> roomOptionExists(roomId) == exists);
    }

    private WebElement fixedLectureForm() {
        return visible(By.xpath("//form[.//h2[contains(., 'تسجيل جدول ثابت')]]"));
    }

    private void fill(WebElement scope, By locator, String value) {
        WebElement element = scope.findElement(locator);
        element.clear();
        element.sendKeys(value);
    }

    void acceptConfirmation() {
        wait.until(org.openqa.selenium.support.ui.ExpectedConditions.alertIsPresent())
                .accept();
    }

    boolean buttonDisabled(String visibleText) {
        List<WebElement> buttons = driver.findElements(
                By.xpath("//button[contains(normalize-space(.), '" + escapeXPath(visibleText) + "')]"));
        return !buttons.isEmpty() && !buttons.get(0).isEnabled();
    }

    String escapeCss(String value) {
        return value.replace("\\", "\\\\").replace("'", "\\'");
    }

    private String escapeXPath(String value) {
        if (!value.contains("'")) {
            return value;
        }
        return value.replace("'", "");
    }

    private By requestActionLocator(String requestText, String buttonText) {
        return By.xpath("//*[contains(normalize-space(.), '" + escapeXPath(requestText)
                + "')]/ancestor::div[.//button][1]//button[contains(normalize-space(.), '"
                + escapeXPath(buttonText) + "')]");
    }
}
