package org.carma.automation;

import org.openqa.selenium.WebDriver;

final class UserDashboardPage extends PageObject {
    UserDashboardPage(WebDriver driver) {
        super(driver);
    }

    void open() {
        open("/dashboard");
    }
}
