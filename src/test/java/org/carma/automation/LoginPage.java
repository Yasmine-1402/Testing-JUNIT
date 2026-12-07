package org.carma.automation;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

final class LoginPage extends PageObject {
    private static final By EMPLOYEE_ID = By.id("employeeId");
    private static final By PASSWORD = By.id("password");
    private static final By SUBMIT = By.cssSelector("form button[type='submit']");
    private static final By ERROR = By.cssSelector("div.bg-error-container");

    LoginPage(WebDriver driver) {
        super(driver);
    }

    void open() {
        open("/login");
        visible(EMPLOYEE_ID);
    }

    void submit(String employeeId, String password) {
        enterCredentials(employeeId, password);
        submitCredentials();
    }

    void enterCredentials(String employeeId, String password) {
        fill(EMPLOYEE_ID, employeeId == null ? "" : employeeId);
        fill(PASSWORD, password == null ? "" : password);
    }

    void submitCredentials() {
        click(SUBMIT);
    }

    String errorMessage() {
        return visible(ERROR).getText();
    }

    boolean isLoginFormVisible() {
        return isVisible(EMPLOYEE_ID) && isVisible(PASSWORD);
    }

    void login(String employeeId, String password) {
        submit(employeeId, password);
    }
}
