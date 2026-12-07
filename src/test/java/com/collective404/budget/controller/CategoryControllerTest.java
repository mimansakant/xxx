package com.collective404.budget.controller;

import com.collective404.budget.exception.GlobalExceptionHandler;
import com.collective404.budget.service.BudgetService;
import com.collective404.budget.store.BudgetDataStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HTTP-level tests for category creation.
 */
class CategoryControllerTest {

    /** Category creation endpoint. */
    private static final String CATEGORY_ENDPOINT = "/budget/category";
    /** Header containing the API key. */
    private static final String API_KEY_HEADER = "X-API-Key";
    /** Valid category payload used by controller tests. */
    private static final String CATEGORY_REQUEST = """
            {
              "budgetId": "budget-1",
              "name": "Groceries",
              "limit": 125.50
            }
            """;
    /** API key of the client in the fixture. */
    private static final String API_KEY = "api-key-1";

    /** Mock HTTP client for controller requests. */
    private MockMvc mockMvc;
    /** Controller reused to verify framework handling without advice. */
    private BudgetController controller;

    /** Temporary directory used by the file-backed datastore. */
    @TempDir
    private Path tempDir;

    @BeforeEach
    void setUp() throws Exception {
        Files.writeString(
                tempDir.resolve("clients.json"),
                "[{\"id\":\"client-1\",\"name\":\"Client One\","
                        + "\"apiKey\":\"api-key-1\"}]");
        Files.writeString(
                tempDir.resolve("budgets.json"),
                "[{\"id\":\"budget-1\",\"name\":\"Budget One\","
                        + "\"clientId\":\"client-1\"},"
                        + "{\"id\":\"budget-2\",\"name\":\"Budget Two\","
                        + "\"clientId\":\"client-1\"}]"
        );
        Files.writeString(tempDir.resolve("categories.json"), "[]");
        final BudgetDataStore dataStore = new BudgetDataStore(
                new ObjectMapper(), tempDir);
        controller = new BudgetController(new BudgetService(dataStore));
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void createCategoryReturnsCreatedCategoryWithInitialAmounts()
            throws Exception {
        mockMvc.perform(post(CATEGORY_ENDPOINT)
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CATEGORY_REQUEST))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.budgetId").value("budget-1"))
                .andExpect(jsonPath("$.name").value("Groceries"))
                .andExpect(jsonPath("$.budgetName").value("Budget One"))
                .andExpect(jsonPath("$.limit").value(125.50))
                .andExpect(jsonPath("$.amountSpent").value(0.00))
                .andExpect(jsonPath("$.remainingAmount").value(125.50));
    }

    @Test
    void createCategoryCreatesNamedBudgetWhenBudgetIdIsOmitted()
            throws Exception {
        mockMvc.perform(post(CATEGORY_ENDPOINT)
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "budgetName": "Monthly",
                                  "name": "Groceries",
                                  "limit": 125.50
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.budgetId").isNotEmpty())
                .andExpect(jsonPath("$.budgetName").value("Monthly"));
    }

    @Test
    void createCategoryRequiresBudgetNameWhenBudgetIdIsOmitted()
            throws Exception {
        mockMvc.perform(post(CATEGORY_ENDPOINT)
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Groceries",
                                  "limit": 125.50
                                }
                                """))
                .andExpect(status().isBadRequest())
                                .andExpect(content().string(containsString(
                                        "budgetName is required when "
                                                + "budgetId is omitted")));
    }

    @Test
    void createCategoryReturnsBadRequestForInvalidInput() throws Exception {
        mockMvc.perform(post(CATEGORY_ENDPOINT)
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "budgetId": "budget-1",
                                  "name": "123!@#",
                                  "limit": 125.50
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(
                        containsString("invalid category name")));
    }

    @Test
    void createCategoryReturnsNotFoundForUnknownBudget() throws Exception {
        mockMvc.perform(post(CATEGORY_ENDPOINT)
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "budgetId": "missing-budget",
                                  "name": "Groceries",
                                  "limit": 125.50
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(content().string(
                        containsString("Not found: Budget ID not found")));
    }

    @Test
    void createCategoryReturnsForbiddenForBudgetOwnedByAnotherClient()
            throws Exception {
        Files.writeString(
                tempDir.resolve("budgets.json"),
                "[{\"id\":\"budget-1\",\"name\":\"Budget One\","
                        + "\"clientId\":\"another-client\"}]"
        );

        mockMvc.perform(post(CATEGORY_ENDPOINT)
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "budgetId": "budget-1",
                                  "name": "Groceries",
                                  "limit": 125.50
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString(
                        "Budget ID does not belong to this client")));
    }

    @Test
    void createCategoryReturnsConflictIncludingExistingCategoryId()
            throws Exception {
        final String request = """
                {
                  "budgetId": "budget-1",
                  "name": "Groceries",
                  "limit": 125.50
                }
                """;
        mockMvc.perform(post(CATEGORY_ENDPOINT)
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());
        mockMvc.perform(post(CATEGORY_ENDPOINT)
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString(
                        "Conflict: Category with given name already exists")));
    }

    @Test
    void createCategoryReturnsBadRequestForMalformedJson() throws Exception {
        final MockMvc mvcWithoutExceptionAdvice =
                MockMvcBuilders.standaloneSetup(controller).build();
        mvcWithoutExceptionAdvice.perform(post(CATEGORY_ENDPOINT)
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createCategoryReturnsUnauthorizedForUnknownApiKey() throws Exception {
        mockMvc.perform(post(CATEGORY_ENDPOINT)
                        .header("X-API-Key", "unknown-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "budgetId": "budget-1",
                                  "name": "Groceries",
                                  "limit": 125.50
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(
                        containsString("Invalid API key")));
    }

    @Test
    void createCategoryReturnsUnauthorizedWhenApiKeyIsMissing()
            throws Exception {
        mockMvc.perform(post(CATEGORY_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "budgetId": "budget-1",
                                  "name": "Groceries",
                                  "limit": 125.50
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(
                        containsString("Invalid API key")));
    }
}
