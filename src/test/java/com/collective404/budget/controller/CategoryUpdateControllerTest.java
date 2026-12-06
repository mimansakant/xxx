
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests for the budget controller.
 */
class CategoryUpdateControllerTest {

    /** Category update endpoint. */
    private static final String ENDPOINT = "/budget/category";
    /** Header containing the API key. */
    private static final String API_KEY_HEADER = "X-API-Key";
    /** API key used to authenticate category updates. */
    private static final String API_KEY = "client-key";

    /** Mock HTTP client for controller requests. */
    private MockMvc mockMvc;
    /** Controller reused to verify framework handling without advice. */
    private BudgetController controller;

    /** Temporary directory used by the file-backed datastore. */
    @TempDir
    private Path tempDir;

    @BeforeEach
    void setUp() throws Exception {
        Files.writeString(tempDir.resolve("clients.json"), """
            [{"id": "client-1", "name": "Client One",
              "apiKey": "client-key"}]
            """);

        Files.writeString(tempDir.resolve("budgets.json"), """
            [
                {"id": "budget-1", "name": "Budget One",
                "clientName": "Client One"}
            ]
            """);

        Files.writeString(tempDir.resolve("categories.json"), """
            [
                {
                    "budgetId": "budget-1",
                    "id": "category-1",
                    "name": "Groceries",
                    "limit": 200.00
                },
                {
                    "budgetId": "budget-1",
                    "id": "category-2",
                    "name": "Rent",
                    "limit": 1000.00
                }
            ]
            """);

        Files.writeString(tempDir.resolve("purchases.json"), "[]");

        final BudgetDataStore dataStore = new BudgetDataStore(
            new ObjectMapper(), tempDir);

        controller = new BudgetController(new BudgetService(dataStore));
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void updateCategoryReturnsOk() throws Exception {
        mockMvc.perform(patch(ENDPOINT)
                .header(API_KEY_HEADER, API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "budgetId": "budget-1",
                        "categoryId": "category-1",
                        "name": "Food",
                        "limit": 150.00
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value("category-1"))
            .andExpect(jsonPath("$.name").value("Food"))
            .andExpect(jsonPath("$.limit").value(150.00));
    }

    @Test
    void updateCategoryNameOnly() throws Exception {
        mockMvc.perform(patch(ENDPOINT)
                .header(API_KEY_HEADER, API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "budgetId": "budget-1",
                        "categoryId": "category-1",
                        "name": "Food"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Food"))
            .andExpect(jsonPath("$.limit").value(200.00));
    }

    @Test
    void updateCategoryLimitOnly() throws Exception {
        mockMvc.perform(patch(ENDPOINT)
                .header(API_KEY_HEADER, API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "budgetId": "budget-1",
                        "categoryId": "category-1",
                        "limit": 150.00
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Groceries"))
            .andExpect(jsonPath("$.limit").value(150.00));
    }

    @Test
    void updateCategoryReturnsBadRequest() throws Exception {
        mockMvc.perform(patch(ENDPOINT)
                .header(API_KEY_HEADER, API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "budgetId": "budget-1",
                        "categoryId": "category-1"
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(content().string(containsString(
                        "no update fields provided")));
    }

    @Test
    void updateCategoryReturnsNotFound() throws Exception {
        mockMvc.perform(patch(ENDPOINT)
                .header(API_KEY_HEADER, API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "budgetId": "budget-1",
                        "categoryId": "missing-category",
                        "name": "Food"
                    }
                    """))
            .andExpect(status().isNotFound())
            .andExpect(content().string(
                        containsString("categoryId not found")));
    }

    @Test
    void updateCategoryReturnsConflict() throws Exception {
        mockMvc.perform(patch(ENDPOINT)
                .header(API_KEY_HEADER, API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "budgetId": "budget-1",
                        "categoryId": "category-1",
                        "name": "rEnT"
                    }
                    """))
            .andExpect(status().isConflict())
            .andExpect(content().string(containsString(
                        "category with given name already exists")));
    }

    @Test
    void updateCategoryReturnsBadRequestForMalformedJson() throws Exception {
        final MockMvc mvcWithoutExceptionAdvice =
                MockMvcBuilders.standaloneSetup(controller).build();
        mvcWithoutExceptionAdvice.perform(patch(ENDPOINT)
                .header(API_KEY_HEADER, API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void updateCategoryReturns500WhenDataUnavailable() throws Exception {
        Files.delete(tempDir.resolve("purchases.json"));

        mockMvc.perform(patch(ENDPOINT)
                .header(API_KEY_HEADER, API_KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "budgetId": "budget-1",
                        "categoryId": "category-1",
                        "name": "Food"
                    }
                    """))
            .andExpect(status().isInternalServerError())
            .andExpect(content().string(containsString(
                        "An unexpected error occurred")));
    }

    @Test
    void updateCategoryRejectsWrongClient() throws Exception {
        Files.writeString(tempDir.resolve("clients.json"),
            """
            [
                {"id": "client-1", "name": "Client One",
                 "apiKey": "client-key"},
                {"id": "client-2", "name": "Client Two",
                 "apiKey": "other-key"}
            ]
            """);

        mockMvc.perform(patch(ENDPOINT)
                .header(API_KEY_HEADER, "other-key")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "budgetId": "budget-1",
                        "categoryId": "category-1",
                        "name": "Food"
                    }
                    """))
            .andExpect(status().isForbidden())
            .andExpect(content().string(containsString(
                        "budgetId does not belong to this client")));
    }
}
