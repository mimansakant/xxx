# Browser testing with Playwright for Java

The client module owns the browser UI, so Playwright is configured in
`client/pom.xml` and its browser tests live under
`client/src/test/java/com/collective404/bankclient/e2e/`. The service root
`pom.xml` remains focused on the Budget Service and its API tests.

The `browser-e2e` Maven profile runs `*IT.java` tests using Maven Failsafe.
These tests start the client application on a random local port with an
in-memory H2 database. The initial `ClientBrowserSmokeIT` test opens the client
in Chromium and checks that the sign-in page and its fields render. It is a
setup smoke test, not yet a full login or client/service user workflow.

## Requirements

- Java 21
- Maven
- Chromium installed through Playwright

Playwright for Java includes its browser-driver runtime; a separate Node.js
installation is not required for this Java test setup. Docker is not required.
The browser test starts the Harbor client itself, so no separately running
client or Budget Service is required for the smoke test.

## Install Chromium

Run this once from the repository root. Maven downloads Playwright and its
required browser binaries into the local machine's Playwright cache:

**Windows Command Prompt or PowerShell**

```bat
mvn -f client/pom.xml -Pbrowser-e2e test-compile exec:java "-Dexec.mainClass=com.microsoft.playwright.CLI" "-Dexec.args=install chromium" "-Dexec.classpathScope=test"
```

**macOS/Linux**

```sh
mvn -f client/pom.xml -Pbrowser-e2e test-compile exec:java \
  "-Dexec.mainClass=com.microsoft.playwright.CLI" \
  "-Dexec.args=install chromium" \
  "-Dexec.classpathScope=test"
```

Repeat the install command after upgrading the Playwright dependency to a
version that uses a different browser build.

## Run the browser test

Run from the repository root. Failsafe starts the client in the test process
on a random local port, uses an in-memory H2 database, and disables demo-user
seeding. The Budget Service does not need to be running because this smoke
test only opens the sign-in page.

```sh
mvn -f client/pom.xml -Pbrowser-e2e verify
```

The browser test runs headlessly. Failsafe results are written under
`client/target/failsafe-reports/`. A non-zero Maven exit code means the browser
test run failed.

The ordinary client unit-test command remains:

```sh
mvn -f client/pom.xml test
```

It does not run the browser smoke test. Use the `browser-e2e` profile when the
browser test is required.

## Adding real user workflows

Add browser tests to the same `e2e` package with the `*IT.java` suffix. Prefer
accessible locators such as `getByRole` and `getByLabel`, and assert outcomes a
user can observe: the budget appears, a purchase is listed, a total changes,
or an error is displayed.

For workflows that sign in, create budgets, or add purchases, start the Budget
Service with dedicated test data and configure the client to use that service.
Do not rely on shared demo data that may have been changed by a prior run. Use
a unique test user and reset or isolate both the service's JSON data and the
client's database between runs. Configure the service URL and API key through
environment variables; never commit real credentials.

The browser currently exercises the client UI and the client backend. The
smoke test above only verifies that the login UI loads; it does not yet verify
sign-in, account/budget creation, purchases, filtering, or service integration.
