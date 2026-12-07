# Room booking browser automation

Java 17, Selenium WebDriver, and JUnit 5 tests are under `src/test/java`. Page objects own the application locators and browser actions; test methods own assertions. Test data is in `src/test/resources/automation.properties` and `test-data.properties`; credentials and deployment-specific values are read from environment variables, never stored in the repository.

## Safety and run

The application source currently initializes Firebase project `srd-system` directly. **Do not run these browser tests against that configuration or a production backend.** First serve an isolated test build of the app configured for local Firebase Auth and Firestore emulators, and set `AUTOMATION_APP_FIREBASE_PROJECT_ID` to the project id used by that build. The suite will abort before opening a browser unless `AUTOMATION_BACKEND_ISOLATED=true`, both emulator host variables are set, and the app/project ids match and are not `srd-system`.

1. Start the isolated app at `http://localhost:5173` (override with `AUTOMATION_BASE_URL`).
2. Set `FIREBASE_AUTH_EMULATOR_HOST`, `FIRESTORE_EMULATOR_HOST`, `AUTOMATION_FIREBASE_PROJECT_ID`, `AUTOMATION_APP_FIREBASE_PROJECT_ID`, and `AUTOMATION_BACKEND_ISOLATED=true`. The source Firebase config is also checked; point `AUTOMATION_APP_SOURCE_FILE` to the isolated app's `firebase.js`, which must explicitly connect both emulators.
3. Supply the `TEST_*` environment values referenced by `src/test/resources/test-data.properties`. Use dedicated emulator fixtures/accounts; do not use real account credentials. Test account passwords are environment-only. JUT-012 needs the seeded profile UID; JUT-016 needs a comma-separated list of active booking document IDs; JUT-015 needs a unique room number for the run.
4. Run `.\mvnw.cmd test` from this folder. Chrome/ChromeDriver must be available; Selenium Manager resolves the matching driver.

If isolation or required fixtures are missing, tests are reported as skipped rather than passed. **JUT-010 is explicitly disabled/blocked:** this Firebase Web SDK's `getDocs()` uses a shared snapshot-listener transport, so URL-blocking `documents:runQuery` would not deterministically fail only the availability query; the case needs an injectable Firestore boundary or a query-specific emulator failure hook. JUT-012, JUT-015, and JUT-016 perform read-only REST readback from the same loopback emulator after the UI action; the reader refuses non-emulator hosts. Mutating scenarios require pre-seeded emulator fixtures and are independent: provide unique records per case or reset the emulator between runs. Boundary cases require `TEST_CONTROLLED_CLOCK_ISO` and exact visible slot labels/dates; edit-form time values must match the app's select option values.

The suite writes `target/junit-report\index.html` plus per-step screenshots and creates `target/junit-report.zip`. The report is local only; automatic NEXUS publication is unavailable in this environment.
