
package com.collective404.bankclient.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;

import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:playwright-workflow;DB_CLOSE_DELAY=-1",
                "bank.client.demo-seed.enabled=true"
        })
class ClientBrowserWorkflowIT {

    private static Playwright playwright;

    @LocalServerPort
    private int port;

    private Browser browser;
    private Page page;

    private static final String PASSWORD = "E2eTestPassword!2026";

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
        page.navigate("http://127.0.0.1:" + port);
    }

    @AfterEach
    void closeBrowser() {
        if (browser != null) {
            browser.close();
        }
    }

    private String registerUser() {
        String username = "e2e_" + UUID.randomUUID()
                .toString().substring(0, 8);

        page.locator("#signupTab").click();
        page.locator("#authUsername").fill(username);
        page.locator("#authPassword").fill(PASSWORD);
        page.locator("#authSubmit").click();

        assertThat(page.locator("#appView")).isVisible();
        assertThat(page.locator("#usernameLabel")).hasText(username);

        return username;
    }

    @Test
    void registersSignsOutAndSignsBackIn() {
        String username = registerUser();

        page.locator("#logoutButton").click();
        assertThat(page.locator("#authView")).isVisible();

        page.locator("#loginTab").click();
        page.locator("#authUsername").fill(username);
        page.locator("#authPassword").fill(PASSWORD);
        page.locator("#authSubmit").click();

        assertThat(page.locator("#appView")).isVisible();
        assertThat(page.locator("#usernameLabel")).hasText(username);
    }

    @Test
    void createsAccountAndDisplaysItInAccountList() {
        registerUser();

        page.locator(".main-nav [data-nav='accounts']").click();

        assertThat(page.locator("#accountsPage")).isVisible();

        page.locator("#accountForm input[name='name']")
                .fill("E2E Checking");

        page.locator("#accountForm select[name='type']")
                .selectOption("checking");

        page.locator("#accountForm input[name='institution']")
                .fill("Test Bank");

        page.locator("#accountForm button[type='submit']").click();

        assertThat(page.locator("#accountsList"))
                .containsText("E2E Checking");

        assertThat(page.locator("#accountsList"))
                .containsText("Test Bank");
    }


    @Test
    void demoUserCanViewSeededBudgets() {
        page.locator("#loginTab").click();
        page.locator("#authUsername").fill("harbor.alex");
        page.locator("#authPassword").fill("HarborDemo!2026");
        page.locator("#authSubmit").click();

        assertThat(page.locator("#appView")).isVisible();
        assertThat(page.locator("#usernameLabel"))
                .hasText("harbor.alex");

        openPage("budgets");

        assertThat(page.locator("#budgetsList"))
                .containsText("Monthly household");
        assertThat(page.locator("#budgetsList"))
                .containsText("Home improvement");
        assertThat(page.locator("#budgetsList"))
                .containsText("Dining out");
    }

    private com.microsoft.playwright.Locator purchaseRow(String name) {
        return page.locator("#purchaseHistory tbody tr")
                .filter(new com.microsoft.playwright.Locator.FilterOptions()
                        .setHasText(name));
    }

    @Test
    void editsPersonalPurchaseAndChecksLinkedRestrictions() {
        registerUser();

        createBudget("Personal Edit Budget", false);
        addPurchase("Personal grocery", "20.00");

        purchaseRow("Personal grocery")
                .locator("[data-edit-purchase]").click();

        assertThat(page.locator("#editPurchaseDialog"))
                .isVisible();

        page.locator("#editPurchaseForm input[name='name']")
                .fill("Updated grocery");

        page.locator("#editPurchaseForm input[name='amount']")
                .fill("35.00");

        page.locator("#editPurchaseForm button[type='submit']")
                .click();

        assertThat(page.locator("#appNotice"))
                .hasText("Purchase updated.");

        assertThat(purchaseRow("Updated grocery"))
                .containsText("$35.00");

        createAccount();
        createBudget("Linked Edit Budget", true);
        addPurchase("Linked grocery", "15.00");

        purchaseRow("Linked grocery")
                .locator("[data-edit-purchase]").click();

        assertThat(page.locator("#editPurchaseDialog"))
                .isVisible();

        assertThat(page.locator("#editPurchaseForm input[name='name']"))
                .hasAttribute("readonly", "");

        assertThat(page.locator("#editPurchaseForm input[name='amount']"))
                .hasAttribute("readonly", "");

        assertThat(page.locator("#editPurchaseForm input[name='date']"))
                .hasAttribute("readonly", "");

        assertThat(page.locator("#editPurchaseForm select[name='categoryId']"))
                .isEnabled();

        page.locator("#closeEditDialog").click();
    }

    @Test
    void filtersAndDeletesPurchaseAndChecksTotals() {
        registerUser();
        createAccount();
        createBudget("Filter Budget", true);

        String today = java.time.LocalDate.now().toString();
        String yesterday = java.time.LocalDate.now()
                .minusDays(1).toString();

        openPage("purchases");

        page.locator("#purchaseForm input[name='date']")
                .fill(yesterday);
        addPurchase("Earlier grocery", "20.00");

        page.locator("#purchaseForm input[name='date']")
                .fill(today);
        addPurchase("Today grocery", "30.00");

        page.locator("#historyFrom").fill(today);
        page.locator("#historyTo").fill(today);

        page.locator("#historyAccount").selectOption(
                new com.microsoft.playwright.options.SelectOption()
                        .setLabel("E2E Checking · checking"));

        page.locator("#historyBudget").selectOption(
                new com.microsoft.playwright.options.SelectOption()
                        .setLabel("Filter Budget · E2E Checking"));

        page.locator("#historyApply").click();

        assertThat(purchaseRow("Today grocery")).isVisible();
        assertThat(purchaseRow("Earlier grocery")).hasCount(0);

        page.onceDialog(dialog -> dialog.accept());

        purchaseRow("Today grocery")
                .locator("[data-delete-purchase]").click();

        assertThat(page.locator("#appNotice"))
                .hasText("Purchase deleted.");

        assertThat(purchaseRow("Today grocery")).hasCount(0);

        openPage("overview");

        assertThat(page.locator("#metricSpent"))
                .hasText("$20.00");

        assertThat(page.locator("#metricRemaining"))
                .hasText("$480.00");

        assertThat(page.locator("#metricCount"))
                .hasText("1");
    }



    private void openPage(String name) {
        page.locator(".main-nav [data-nav='" + name + "']").click();
        assertThat(page.locator("#" + name + "Page")).isVisible();
    }

    private void createAccount() {
        openPage("accounts");

        page.locator("#accountForm input[name='name']")
                .fill("E2E Checking");

        page.locator("#accountForm select[name='type']")
                .selectOption("checking");

        page.locator("#accountForm input[name='institution']")
                .fill("Test Bank");

        page.locator("#accountForm button[type='submit']").click();

        assertThat(page.locator("#accountsList"))
                .containsText("E2E Checking");

        assertThat(page.locator("#appNotice"))
                .hasText("Account added.");
    }

    private void createBudget(String name, boolean linked) {
        openPage("budgets");

        page.locator("#budgetForm input[name='name']")
                .fill(name);

        if (linked) {
            page.locator("#budgetAccount")
                    .selectOption("E2E Checking · checking",
                            new com.microsoft.playwright.Locator.SelectOptionOptions());
        } else {
            page.locator("#budgetAccount").selectOption("");
        }

        page.locator("#budgetForm input[name='firstCategory']")
                .fill("Groceries");

        page.locator("#budgetForm input[name='firstCategoryLimit']")
                .fill("500.00");

        page.locator("#budgetForm button[type='submit']").click();

        assertThat(page.locator("#budgetsList"))
                .containsText(name);

        assertThat(page.locator("#appNotice"))
                .hasText("Budget created and connected.");
    }

    private void addPurchase(String name, String amount) {
        openPage("purchases");

        page.locator("#purchaseForm input[name='name']")
                .fill(name);

        page.locator("#purchaseForm input[name='amount']")
                .fill(amount);

        page.locator("#purchaseCategory").selectOption("");

        page.locator("#purchaseForm button[type='submit']").click();

        assertThat(page.locator("#purchaseHistory"))
                .containsText(name);

        assertThat(page.locator("#appNotice"))
                .containsText("Purchase added");
    }

    @Test
    void createsAccountLinkedBudgetAndCategory() {
        registerUser();
        createAccount();
        createBudget("E2E Monthly Budget", true);

        page.locator("#budgetsList .budget-card")
                .filter(new com.microsoft.playwright.Locator.FilterOptions()
                        .setHasText("E2E Monthly Budget")).click();

        assertThat(page.locator("#categoryManager")).isVisible();

        page.locator("#categoryForm input[name='name']")
                .fill("Dining");

        page.locator("#categoryForm input[name='limit']")
                .fill("200.00");

        page.locator("#categoryForm button[type='submit']").click();

        assertThat(page.locator("#managedCategories"))
                .containsText("Dining");

        assertThat(page.locator("#appNotice"))
                .hasText("Category added.");
    }

    @Test
    void addsPurchaseAndChecksSuggestedCategoryAndTotals() {
        registerUser();
        createAccount();
        createBudget("E2E Shopping Budget", true);

        addPurchase("Grocery market", "25.00");

        com.microsoft.playwright.Locator row =
                page.locator("#purchaseHistory tbody tr")
                        .filter(new com.microsoft.playwright.Locator.FilterOptions()
                                .setHasText("Grocery market"));

        assertThat(row).containsText("Groceries");
        assertThat(row).containsText("Suggested");

        openPage("overview");

        assertThat(page.locator("#metricSpent"))
                .hasText("$25.00");

        assertThat(page.locator("#metricRemaining"))
                .hasText("$475.00");
    }

    @Test
    void createsPersonalBudgetAndUpdatesReport() {
        registerUser();
        createBudget("E2E Personal Budget", false);

        addPurchase("Food market", "30.00");

        openPage("overview");

        assertThat(page.locator("#metricLimit"))
                .hasText("$500.00");

        assertThat(page.locator("#metricSpent"))
                .hasText("$30.00");

        assertThat(page.locator("#metricRemaining"))
                .hasText("$470.00");

        assertThat(page.locator("#metricCount"))
                .hasText("1");
    }
}
