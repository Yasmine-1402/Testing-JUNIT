package org.carma.automation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.ui.WebDriverWait;

class RoomBookingAcceptanceTests extends AutomationTestBase {

    @Test
    @DisplayName("JUT-001 — Login rejects empty credentials")
    void loginRejectsEmptyCredentials() throws Throwable {
        LoginPage page = loginPage();
        step("Open the login page", page::open);
        step("Leave employee ID and password empty", () -> page.enterCredentials("", ""));
        step("Submit the empty login form", page::submitCredentials);
        step("Verify the required message and signed-out route", () -> {
            assertFalse(page.errorMessage().isBlank());
            assertEquals("/login", page.currentPath());
        });
    }

    @Test
    @DisplayName("JUT-002 — Login rejects invalid credentials")
    void loginRejectsInvalidCredentials() throws Throwable {
        String employeeId = AutomationConfig.fixture("login.invalid.employee_id");
        String password = AutomationConfig.fixture("login.invalid.password");
        LoginPage page = loginPage();
        step("Open the signed-out login page", page::open);
        step("Enter isolated invalid-credential fixtures", () -> page.enterCredentials(employeeId, password));
        step("Submit the invalid login form", page::submitCredentials);
        step("Verify authentication did not leave the login route and an error is shown", () -> {
            assertFalse(page.errorMessage().isBlank());
            assertEquals("/login", page.currentPath());
        });
    }

    @Test
    @DisplayName("JUT-003 — Registration rejects mismatched passwords")
    void registrationRejectsMismatchedPasswords() throws Throwable {
        String employeeId = AutomationConfig.fixture("registration.unique.employee_id");
        String password = AutomationConfig.setting("registration.password");
        String confirmation = AutomationConfig.setting("registration.confirmation.password");
        RegistrationPage page = new RegistrationPage(driver());
        step("Open registration", page::open);
        step("Enter a unique fixture ID and mismatched passwords",
                () -> page.enterDetails(AutomationConfig.fixture("registration.name"), employeeId, password, confirmation));
        step("Submit without creating an account", page::submitRegistration);
        step("Verify the mismatch message and remain on registration", () -> {
            assertTrue(page.errorMessage().contains("كلمات المرور غير متطابقة"));
            assertEquals("/register", page.currentPath());
        });
    }

    @Test
    @DisplayName("JUT-004 — Employee cannot open admin route")
    void employeeCannotOpenAdminRoute() throws Throwable {
        AdminPage page = new AdminPage(driver());
        step("Authenticate the isolated employee fixture", () ->
                loginAs("login.employee.employee_id", "login.employee.password"));
        step("Request the protected admin route", page::open);
        step("Wait for the role guard to resolve", () -> page.waitForPath("/dashboard"));
        step("Verify employee is redirected away from administration",
                () -> assertEquals("/dashboard", page.currentPath()));
    }

    @Test
    @DisplayName("JUT-005 — Employee lead time just below 24 hours is rejected")
    void employeeLeadTimeJustBelow24HoursIsRejected() throws Throwable {
        String employeeId = AutomationConfig.fixture("login.employee.employee_id");
        String password = AutomationConfig.fixture("login.employee.password");
        String date = AutomationConfig.fixture("booking.employee.slot_below.date");
        String room = AutomationConfig.fixture("booking.employee.room");
        String slot = AutomationConfig.fixture("booking.employee.slot_below");
        String clock = AutomationConfig.fixture("booking.controlled_clock");
        BookingPage page = new BookingPage(driver());
        step("Authenticate and prepare the employee booking form", () -> {
            loginPage().open();
            loginPage().login(employeeId, password);
            page.useControlledClock(clock);
            page.open();
        });
        step("Select the fixture room, date, and 23h59m slot", () -> {
            page.chooseRoom(room);
            page.chooseDate(date);
            page.chooseSlot(slot);
        });
        step("Allow lead-time validation to settle", () -> page.bodyText());
        step("Verify the lead-time error is visible and progression is disabled", () -> {
            assertTrue(page.leadTimeErrorVisible());
            assertTrue(page.progressionDisabled());
        });
    }

    @Test
    @DisplayName("JUT-006 — Employee lead time at 24 hours is allowed")
    void employeeLeadTimeAt24HoursIsAllowed() throws Throwable {
        String employeeId = AutomationConfig.fixture("login.employee.employee_id");
        String password = AutomationConfig.fixture("login.employee.password");
        String date = AutomationConfig.fixture("booking.employee.slot_at.date");
        String room = AutomationConfig.fixture("booking.employee.room");
        String slot = AutomationConfig.fixture("booking.employee.slot_at");
        String clock = AutomationConfig.fixture("booking.controlled_clock");
        BookingPage page = new BookingPage(driver());
        step("Authenticate and prepare the employee booking form", () -> {
            loginPage().open();
            loginPage().login(employeeId, password);
            page.useControlledClock(clock);
            page.open();
        });
        step("Select the fixture room, date, and 24-hour boundary slot", () -> {
            page.chooseRoom(room);
            page.chooseDate(date);
            page.chooseSlot(slot);
        });
        step("Allow lead-time validation to settle", () -> page.bodyText());
        step("Verify the boundary is not blocked", () -> {
            assertFalse(page.leadTimeErrorVisible());
            assertTrue(page.progressionEnabled());
        });
    }

    @Test
    @DisplayName("JUT-007 — Secretary lead time and room category are enforced")
    void secretaryLeadTimeAndRoomCategoryAreEnforced() throws Throwable {
        String employeeId = AutomationConfig.fixture("login.secretary.employee_id");
        String password = AutomationConfig.fixture("login.secretary.password");
        String room = AutomationConfig.fixture("booking.secretary.room");
        String dateBelow = AutomationConfig.fixture("booking.secretary.slot_below.date");
        String dateAt = AutomationConfig.fixture("booking.secretary.slot_at.date");
        String slotBelow = AutomationConfig.fixture("booking.secretary.slot_below");
        String slotAt = AutomationConfig.fixture("booking.secretary.slot_at");
        String unavailableLectureRoom = AutomationConfig.fixture("booking.secretary.lecture_room_unavailable");
        String clock = AutomationConfig.fixture("booking.controlled_clock");
        BookingPage page = new BookingPage(driver());
        step("Authenticate secretary and load available rooms", () -> {
            loginPage().open();
            loginPage().login(employeeId, password);
            page.useControlledClock(clock);
            page.open();
        });
        step("Inspect category choices and test the 47h59m slot", () -> {
            assertFalse(page.categoryOptions().contains(unavailableLectureRoom));
            page.chooseRoom(room);
            page.chooseDate(dateBelow);
            page.chooseSlot(slotBelow);
        });
        step("Verify the earlier slot is blocked, then test the 48-hour slot", () -> {
            assertTrue(page.leadTimeErrorVisible());
            page.chooseDate(dateAt);
            page.chooseSlot(slotAt);
        });
        step("Verify the 48-hour slot is allowed", () -> {
            assertFalse(page.leadTimeErrorVisible());
            assertTrue(page.progressionEnabled());
        });
    }

    @Test
    @DisplayName("JUT-008 — Admin retains requested room when it is free")
    void adminRetainsRequestedRoomWhenItIsFree() throws Throwable {
        String requestId = AutomationConfig.fixture("admin.request.free.id");
        String requestedRoom = AutomationConfig.fixture("admin.requested_room_id");
        AdminPage page = new AdminPage(driver());
        step("Authenticate admin and open pending requests", () -> {
            loginAs("login.admin.employee_id", "login.admin.password");
            page.openRequests();
        });
        step("Open availability allocation for the free-room request",
                () -> page.clickButtonInRegion(requestId, "اعتماد وتخصيص"));
        step("Wait for available-room lookup and inspect the chosen room", page::bodyText);
        step("Verify the requested free room remains selected",
                () -> assertEquals(requestedRoom, page.lastVisibleSelectedDropdownValue()));
    }

    @Test
    @DisplayName("JUT-009 — Admin selects fallback room when requested room is unavailable")
    void adminSelectsFallbackRoomWhenRequestedRoomIsUnavailable() throws Throwable {
        String requestId = AutomationConfig.fixture("admin.request.occupied.id");
        String fallbackRoom = AutomationConfig.fixture("admin.first_free_room_id");
        AdminPage page = new AdminPage(driver());
        step("Authenticate admin and open pending requests", () -> {
            loginAs("login.admin.employee_id", "login.admin.password");
            page.openRequests();
        });
        step("Open availability allocation for the occupied-room request",
                () -> page.clickButtonInRegion(requestId, "اعتماد وتخصيص"));
        step("Wait for availability lookup to finish", page::bodyText);
        step("Verify the first free fixture room is selected",
                () -> assertEquals(fallbackRoom, page.lastVisibleSelectedDropdownValue()));
    }

    @Test
    @Disabled("BLOCKED: Firebase Web SDK getDocs uses a shared snapshot-listener transport; URL-blocking runQuery is not a deterministic isolated failure trigger.")
    @DisplayName("JUT-010 — BLOCKED: Admin availability-query failure cleanup")
    void adminClearsCheckingStateAfterAvailabilityFailure() throws Throwable {
        org.junit.jupiter.api.Assertions.fail(
                "BLOCKED: requires an injectable Firestore query boundary or a query-specific emulator failure hook.");
    }

    @Test
    @DisplayName("JUT-011 — Unauthenticated route redirects to login")
    void unauthenticatedRouteRedirectsToLogin() throws Throwable {
        PageObject page = new PageObject(driver()) {};
        step("Open a protected route without a session", () -> page.open(
                AutomationConfig.fixture("routes.protected_url")));
        step("Wait for the authentication guard", () -> page.waitForPath("/login"));
        step("Verify login is displayed", () -> assertEquals("/login", page.currentPath()));
        step("Verify the login form is ready", () ->
                assertTrue(new LoginPage(driver()).isLoginFormVisible()));
    }

    @Test
    @DisplayName("JUT-012 — Expired temporary admin access is revoked")
    void expiredTempAdminAccessIsRevoked() throws Throwable {
        String employeeId = AutomationConfig.fixture("login.temp_admin.employee_id");
        String password = AutomationConfig.fixture("login.temp_admin.password");
        String userId = AutomationConfig.fixture("auth.temp_admin_uid");
        AutomationConfig.fixture("auth.temp_admin_role");
        AutomationConfig.fixture("auth.expired_access_end");
        UserDashboardPage page = new UserDashboardPage(driver());
        FirestoreEmulatorReader firestore = new FirestoreEmulatorReader();
        JsonNode[] updatedUser = new JsonNode[1];
        step("Authenticate the isolated expired temporary-admin fixture", () -> {
            loginPage().open();
            loginPage().login(employeeId, password);
        });
        step("Allow the AuthContext role refresh to complete", () -> page.waitForPath("/dashboard"));
        step("Wait for the emulator profile revocation to finish", () ->
                new WebDriverWait(driver(), Duration.ofSeconds(15)).until(browser -> {
                    updatedUser[0] = firestore.readDocument("users", userId);
                    return "employee".equals(firestore.stringField(updatedUser[0], "role"))
                            && firestore.nullField(updatedUser[0], "tempAccessEnd")
                            && firestore.nullField(updatedUser[0], "collegeName");
                }));
        step("Verify role and temporary-access fields were cleared", () -> {
            assertEquals("employee", firestore.stringField(updatedUser[0], "role"));
            assertTrue(firestore.nullField(updatedUser[0], "tempAccessEnd"));
            assertTrue(firestore.nullField(updatedUser[0], "collegeName"));
            assertFalse(page.currentPath().equals("/admin"));
        });
    }

    @Test
    @DisplayName("JUT-013 — Fixed lecture creates sixteen approved records")
    void fixedLectureCreatesSixteenApprovedRecords() throws Throwable {
        AdminPage page = new AdminPage(driver());
        step("Authenticate admin and open fixed-lecture entry", () -> {
            loginAs("login.admin.employee_id", "login.admin.password");
            page.open();
            page.openFixedLectureForm();
        });
        step("Enter fixture room, course, responsible person, date, weekday, and time", () ->
                page.fillFixedLecture(AutomationConfig.fixture("fixed_lecture.room"),
                        AutomationConfig.fixture("fixed_lecture.course"),
                        AutomationConfig.fixture("fixed_lecture.responsible_name"),
                        AutomationConfig.fixture("fixed_lecture.start_date"),
                        AutomationConfig.fixture("fixed_lecture.weekday"),
                        AutomationConfig.fixture("fixed_lecture.time_range")));
        step("Submit the fixed lecture and confirm creation", page::submitFixedLectureAndConfirm);
        step("Verify the successful sixteen-week result is shown", () ->
                assertTrue(page.lastAlertText().contains("16")));
    }

    @Test
    @DisplayName("JUT-014 — Empty room search filters rooms")
    void emptyRoomSearchFiltersRooms() throws Throwable {
        AdminPage page = new AdminPage(driver());
        String date = AutomationConfig.fixture("search.empty_rooms.date");
        String time = AutomationConfig.fixture("search.empty_rooms.time_slot");
        String roomType = AutomationConfig.fixture("search.empty_rooms.room_type");
        step("Authenticate admin and open room search", () -> {
            loginAs("login.admin.employee_id", "login.admin.password");
            page.open();
        });
        step("Enter isolated search date, time, and room type", () ->
                page.searchEmptyRooms(date, time, roomType));
        step("Run the empty-room search", page::submitEmptyRoomSearch);
        step("Verify excluded and available fixture rooms", () -> {
            String results = page.bodyText();
            assertFalse(results.contains(AutomationConfig.fixture("search.unavailable_room_id")));
            assertFalse(results.contains(AutomationConfig.fixture("search.overlapping_room_id")));
            assertTrue(results.contains(AutomationConfig.fixture("search.available_room_id")));
        });
    }

    @Test
    @DisplayName("JUT-015 — Room addition stores available metadata")
    void roomAdditionStoresAvailableMetadata() throws Throwable {
        AdminPage page = new AdminPage(driver());
        String roomNumber = AutomationConfig.fixture("room.add.number");
        step("Authenticate admin and open room administration", () -> {
            loginAs("login.admin.employee_id", "login.admin.password");
            page.open();
        });
        step("Enter room number, building, floor, capacity, and category", () ->
                page.fillNewRoom(roomNumber, AutomationConfig.fixture("room.add.building"),
                        AutomationConfig.fixture("room.add.floor"),
                        AutomationConfig.fixture("room.add.capacity"),
                        AutomationConfig.fixture("room.add.type")));
        step("Submit the new-room form", page::submitNewRoom);
        step("Verify room status, saved metadata, and ADD_ROOM audit entry", () -> {
            FirestoreEmulatorReader firestore = new FirestoreEmulatorReader();
            JsonNode room = firestore.findByField("rooms", "roomNumber", roomNumber);
            assertNotNull(room, "Expected the created room in the isolated Firestore emulator");
            assertEquals("available", firestore.stringField(room, "status"));
            assertEquals(AutomationConfig.fixture("room.add.building"),
                    firestore.stringField(room, "building"));
            assertEquals(AutomationConfig.fixture("room.add.floor"),
                    firestore.stringField(room, "floor"));
            assertEquals(AutomationConfig.fixture("room.add.capacity"),
                    firestore.stringField(room, "capacity"));
            assertEquals(AutomationConfig.fixture("room.add.type"),
                    firestore.stringField(room, "type"));
            JsonNode audit = firestore.findAuditEntry("ADD_ROOM", roomNumber);
            assertNotNull(audit, "Expected an ADD_ROOM audit entry for the created room");
        });
    }

    @Test
    @DisplayName("JUT-016 — Room deletion migrates active bookings")
    void roomDeletionMigratesActiveBookings() throws Throwable {
        AdminPage page = new AdminPage(driver());
        String roomId = AutomationConfig.fixture("room.delete.selected");
        String replacement = AutomationConfig.fixture("room.delete.replacement");
        step("Authenticate admin and load room deletion form", () -> {
            loginAs("login.admin.employee_id", "login.admin.password");
            page.open();
        });
        step("Select the source room with active fixture bookings", () ->
                page.prepareRoomDeletion(roomId, replacement));
        step("Check active bookings, choose replacement, and confirm migration", () -> {
            page.submitRoomDeletion();
            page.acceptConfirmationIfPresent();
            page.chooseReplacementAndSubmit(replacement);
        });
        step("Verify booking migration, room deletion, and DELETE_ROOM audit", () -> {
            FirestoreEmulatorReader firestore = new FirestoreEmulatorReader();
            assertNull(firestore.readDocument("rooms", roomId), "Deleted room should be absent");
            assertNotNull(firestore.readDocument("rooms", replacement),
                    "Replacement room should remain available");
            String[] bookingIds = AutomationConfig.fixture("room.delete.active_bookings").split(",");
            assertTrue(bookingIds.length > 0, "At least one active booking fixture is required");
            for (String bookingId : bookingIds) {
                JsonNode booking = firestore.readDocument("bookings", bookingId.trim());
                assertNotNull(booking, "Migrated booking should still exist: " + bookingId);
                assertEquals(replacement, firestore.stringField(booking, "roomId"));
            }
            JsonNode audit = firestore.findAuditEntry("DELETE_ROOM", roomId);
            assertNotNull(audit, "Expected a DELETE_ROOM audit entry");
            assertTrue(firestore.stringField(audit, "details").contains(replacement));
            assertTrue(page.lastAlertText().contains("المزامنة بنجاح"));
        });
    }

    @Test
    @DisplayName("JUT-017 — Notification read field is updated")
    void notificationReadFieldIsUpdated() throws Throwable {
        String employeeId = AutomationConfig.fixture("login.notification_employee.employee_id");
        String password = AutomationConfig.fixture("login.notification_employee.password");
        String message = AutomationConfig.fixture("notification.unread.message");
        NotificationsPage page = new NotificationsPage(driver());
        step("Authenticate the notification owner and open the page", () -> {
            loginPage().open();
            loginPage().login(employeeId, password);
            page.open();
        });
        step("Select the seeded unread notification", () -> page.openNotification(message));
        step("Wait for the read field to update", () -> page.waitUntilRead(message));
        step("Verify its unread indicator is removed",
                () -> assertFalse(page.unreadIndicatorVisible(message)));
    }

    @Test
    @DisplayName("JUT-018 — Morning report includes approved today events")
    void morningReportIncludesApprovedTodayEvents() throws Throwable {
        AdminPage page = new AdminPage(driver());
        String today = AutomationConfig.fixture("report.today_date");
        String clock = AutomationConfig.fixture("report.controlled_clock");
        String approved = AutomationConfig.fixture("report.approved_booking_ids");
        String notApproved = AutomationConfig.fixture("report.non_approved_booking_ids");
        step("Authenticate admin and open the isolated current-day report", () -> {
            loginAs("login.admin.employee_id", "login.admin.password");
            page.useControlledClock(clock);
            page.open();
        });
        step("Use the configured current date and fixture booking identifiers",
                () -> assertFalse(today.isBlank()));
        step("Render the source-filtered morning report", page::openMorningReport);
        step("Verify only approved current-date records appear", () -> {
            String report = page.morningReportText();
            assertTrue(report.contains(today));
            assertTrue(report.contains(approved));
            assertFalse(report.contains(notApproved));
        });
    }

    @Test
    @DisplayName("JUT-019 — Manager booking edit updates and notifies")
    void managerBookingEditUpdatesAndNotifies() throws Throwable {
        ManagerPage page = new ManagerPage(driver());
        String room = AutomationConfig.fixture("manager.edit.room");
        String newRoom = AutomationConfig.fixture("manager.edit.new_room");
        String employeeId = AutomationConfig.fixture("login.notification_employee.employee_id");
        String password = AutomationConfig.fixture("login.notification_employee.password");
        String[] notificationBodies = new String[2];
        step("Authenticate manager and open the seeded booking editor", () -> {
            loginAs("login.manager.employee_id", "login.manager.password");
            page.open();
            page.clickRequestAction(room, "تعديل");
        });
        step("Submit the requested room, date, time, purpose, and equipment values", () ->
                page.updateEditForm(newRoom,
                        AutomationConfig.fixture("manager.edit.date"),
                        AutomationConfig.fixture("manager.edit.time"),
                        AutomationConfig.fixture("manager.edit.purpose"),
                        AutomationConfig.fixture("manager.edit.mic"),
                        AutomationConfig.fixture("manager.edit.laptop"),
                        AutomationConfig.fixture("manager.edit.video")));
        step("Inspect the resulting admin and requester notifications", () -> {
            page.logout();
            loginPage().open();
            loginPage().login(AutomationConfig.fixture("login.admin.employee_id"),
                    AutomationConfig.fixture("login.admin.password"));
            NotificationsPage notifications = new NotificationsPage(driver());
            notifications.open();
            notifications.waitForNotification(newRoom);
            notificationBodies[0] = notifications.bodyText();
            page.logout();
            loginPage().open();
            loginPage().login(employeeId, password);
            notifications.open();
            notifications.waitForNotification(newRoom);
            notificationBodies[1] = notifications.bodyText();
        });
        step("Verify both notification audiences received the edited room", () -> {
            assertTrue(notificationBodies[0].contains(newRoom));
            assertTrue(notificationBodies[1].contains(newRoom));
        });
    }

    @Test
    @DisplayName("JUT-020 — Manager approval creates admin notifications")
    void managerApprovalCreatesAdminNotifications() throws Throwable {
        ManagerPage page = new ManagerPage(driver());
        String roomId = AutomationConfig.fixture("manager.approval.room_id");
        String adminEmployeeId = AutomationConfig.fixture("login.admin.employee_id");
        String adminPassword = AutomationConfig.fixture("login.admin.password");
        step("Authenticate manager and load the waiting multi-purpose request", () -> {
            loginAs("login.manager.employee_id", "login.manager.password");
            page.open();
        });
        step("Approve the isolated awaiting-manager-final request",
                () -> page.clickRequestAction(roomId, "اعتماد الطلب"));
        step("Sign in as admin and load its notification feed", () -> {
            assertTrue(page.lastAlertText().contains("الاعتماد النهائي"));
            page.logout();
            loginPage().open();
            loginPage().login(adminEmployeeId, adminPassword);
            NotificationsPage notifications = new NotificationsPage(driver());
            notifications.open();
            notifications.waitForNotification(roomId);
        });
        step("Verify an admin notification names the approved room", () ->
                assertTrue(new NotificationsPage(driver()).bodyText().contains(roomId)));
    }
}
