package org.carma.automation;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

final class RegistrationPage extends PageObject {
    private static final By NAME = By.id("name");
    private static final By EMPLOYEE_ID = By.id("uid");
    private static final By PASSWORD = By.id("pass");
    private static final By CONFIRMATION = By.id("confirm");
    private static final By SUBMIT = By.cssSelector("form button[type='submit']");
    private static final By ERROR = By.cssSelector("div.bg-error-container");

    RegistrationPage(WebDriver driver) {
        super(driver);
    }

    void open() {
        open("/register");
        visible(NAME);
    }

    void submit(String name, String employeeId, String password, String confirmation) {
        enterDetails(name, employeeId, password, confirmation);
        submitRegistration();
    }

    void enterDetails(String name, String employeeId, String password, String confirmation) {
        fill(NAME, name);
        fill(EMPLOYEE_ID, employeeId);
        fill(PASSWORD, password);
        fill(CONFIRMATION, confirmation);
    }

    void submitRegistration() {
        click(SUBMIT);
    }

    String errorMessage() {
        return visible(ERROR).getText();
    }
}
