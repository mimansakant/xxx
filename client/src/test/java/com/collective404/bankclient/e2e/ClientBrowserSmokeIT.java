package com.collective404.bankclient.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Response;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Browser smoke test for the client login page.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:playwright-browser;"
                        + "DB_CLOSE_DELAY=-1",
                "bank.client.demo-seed.enabled=false"
        })
class ClientBrowserSmokeIT {

    private static Playwright playwright;

    @LocalServerPort
    private int port;

    private Browser browser;
    private Page page;

    @BeforeAll
    static void startPlaywright() {
        playwright = Playwright.create();
    }

    @AfterAll
    static void closePlaywright() {
        if (playwright != null) {
            playwright.close();
        }
    }

    @BeforeEach
    void startBrowser() {
        browser = playwright.chromium().launch(
                new BrowserType.LaunchOptions().setHeadless(true));
        page = browser.newPage();
    }

    @AfterEach
    void closeBrowser() {
        if (browser != null) {
            browser.close();
        }
    }

    @Test
    void displaysSignInPage() {
        final Response response =
                page.navigate("http://127.0.0.1:" + port);

        assertNotNull(response, "navigation should return an HTTP response");
        assertEquals(200, response.status(), "the page should load successfully");
        assertTrue(page.title().contains("personal budgeting"),
                "the browser should load the Harbor client");
        assertTrue(page.locator("#authTitle").isVisible(),
                "the sign-in heading should be visible");
        assertTrue(page.getByLabel("Username").isVisible(),
                "the username field should be visible");
        assertTrue(page.getByLabel("Password").isVisible(),
                "the password field should be visible");
    }
}
