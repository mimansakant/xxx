package com.collective404.budget.service;

import com.collective404.budget.exception.BadRequestException;
import com.collective404.budget.exception.BudgetServiceException;
import com.collective404.budget.model.Category;
import com.collective404.budget.store.BudgetDataStore;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for updating a category.
 */
class CategoryUpdateServiceTest {

    /** API key used to authenticate category updates. */
    private static final String API_KEY = "client-key";
    /** Name of the test budget. */
    private static final String BUDGET_ID = "budget-1";
    /** ID of the test category. */
    private static final String CATEGORY_ID = "category-1";
    /** Name of the test category. */
    private static final String CATEGORY_NAME = "Food";
    /** Limit used in category update tests. */
    private static final String CATEGORY_LIMIT = "150.00";
    /** File containing category fixtures. */
    private static final String CATEGORIES_FILE = "categories.json";
    /** File containing purchase fixtures. */
    private static final String PURCHASES_FILE = "purchases.json";

    /** Service under test. */
    private BudgetService service;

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
            [{"id": "budget-1", "name": "Budget One",
              "clientId": "client-1"}]
            """);

        Files.writeString(tempDir.resolve(CATEGORIES_FILE),
            """
            [
                {
                    "budgetId": "budget-1",
                    "id": "category-1",
                    "name": "Groceries",
                    "limit": 200.00
                }
            ]
            """
        );
        Files.writeString(tempDir.resolve(PURCHASES_FILE),
                """
                [
                    {
                        "categoryId": "category-1",
                        "id":"purchase-1",
                        "name":"Trader Joe's purchase",
                        "amount":50.00,
                        "date":"2026-10-28"
                    }
                ]
                """
        );

        final BudgetDataStore dataStore = new BudgetDataStore(
                new ObjectMapper(), tempDir);

        service = new BudgetService(dataStore);
    }

    @Test
    void updatesExistingCategory() throws Exception {

        BudgetService.CategoryUpdateResult result = service.updateCategory(
            API_KEY,
            BUDGET_ID,
            CATEGORY_ID,
            CATEGORY_NAME,
            new BigDecimal(CATEGORY_LIMIT)
        );

        Category updated = result.category();

        assertEquals(CATEGORY_ID, updated.getId());
        assertEquals(CATEGORY_NAME, updated.getName());
        assertEquals(new BigDecimal(CATEGORY_LIMIT), updated.getLimit());
        assertEquals(new BigDecimal("0.00"), result.amountSpent());
        assertEquals(new BigDecimal(CATEGORY_LIMIT), result.remainingAmount());

        ObjectMapper mapper = new ObjectMapper();

        List<Category> savedCategories = mapper.readValue(
                tempDir.resolve(CATEGORIES_FILE).toFile(),
                new TypeReference<List<Category>>() { });

        assertEquals(1, savedCategories.size());
        assertEquals(CATEGORY_NAME, savedCategories.get(0).getName());
        assertEquals(new BigDecimal(CATEGORY_LIMIT),
                savedCategories.get(0).getLimit()
        );
    }

    @Test
    void updatesNameOnly() throws Exception {
        BudgetService.CategoryUpdateResult result = service.updateCategory(
            API_KEY, BUDGET_ID, CATEGORY_ID, CATEGORY_NAME, null);

        Category updated = result.category();
        assertEquals(CATEGORY_NAME, updated.getName());
        assertEquals(new BigDecimal("200.00"), updated.getLimit());
    }

    @Test
    void updatesLimitOnly() throws Exception {
        BudgetService.CategoryUpdateResult result = service.updateCategory(
            API_KEY, BUDGET_ID, CATEGORY_ID, null,
                new BigDecimal(CATEGORY_LIMIT));

        Category updated = result.category();
        assertEquals("Groceries", updated.getName());
        assertEquals(new BigDecimal(CATEGORY_LIMIT), updated.getLimit());
    }

    @Test
    void updatesToLimitEqualsSpent() throws Exception {
        BigDecimal newLimit = new BigDecimal("50.00");
        BudgetService.CategoryUpdateResult result = service.updateCategory(
                API_KEY, BUDGET_ID, CATEGORY_ID, null,
                newLimit);

        Category updated = result.category();
        assertEquals("Groceries", updated.getName());
        assertEquals(newLimit, updated.getLimit());
    }

    @Test
    void updatesToLimitBelowSpent() throws Exception {
        BigDecimal newLimit = new BigDecimal("10.00");
        BudgetService.CategoryUpdateResult result = service.updateCategory(
                API_KEY, BUDGET_ID, CATEGORY_ID, null,
                newLimit);

        Category updated = result.category();
        assertEquals("Groceries", updated.getName());
        assertEquals(newLimit, updated.getLimit());
    }

    @Test
    void rejectsNoUpdateFields() throws Exception {
        BadRequestException exception = assertThrows(
            BadRequestException.class,
            () -> service.updateCategory(
                    API_KEY, BUDGET_ID, CATEGORY_ID, null, null));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertTrue(exception.getMessage().contains(
            "no update fields provided"));
    }

    @Test
    void rejectsInvalidName() throws Exception {
        BadRequestException exception = assertThrows(
            BadRequestException.class,
            () -> service.updateCategory(
                    API_KEY, BUDGET_ID, CATEGORY_ID, "123!@#", null));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertTrue(exception.getMessage().contains("invalid category name"));
    }

    @Test
    void rejectsInvalidLimit() throws Exception {
        BadRequestException exception = assertThrows(
            BadRequestException.class,
            () -> service.updateCategory(
                    API_KEY, BUDGET_ID, CATEGORY_ID, null,
                    new BigDecimal("-50.00")));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertTrue(exception.getMessage().contains("invalid limit"));
    }

    @Test
    void rejectsZeroLimit() throws Exception {
        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> service.updateCategory(
                        API_KEY, BUDGET_ID, CATEGORY_ID, null,
                        new BigDecimal("0")));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertTrue(exception.getMessage().contains("invalid limit"));
    }

    @Test
    void rejectsTooLongLimit() throws Exception {
        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> service.updateCategory(
                        API_KEY, BUDGET_ID, CATEGORY_ID, null,
                        new BigDecimal("200.555")));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertTrue(exception.getMessage().contains("invalid limit"));
    }

    @Test
    void rejectsUnknownCategory() throws Exception {
        BudgetServiceException exception = assertThrows(
            BudgetServiceException.class,
            () -> service.updateCategory(
                    API_KEY, BUDGET_ID, "missing-category",
                    CATEGORY_NAME, null));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertTrue(exception.getMessage().contains("categoryId not found"));
    }

    @Test
    void rejectsDuplicateName() throws Exception {
        Files.writeString(tempDir.resolve(CATEGORIES_FILE), """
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

        BudgetServiceException exception = assertThrows(
                BudgetServiceException.class,
                () -> service.updateCategory(
                        API_KEY, BUDGET_ID, CATEGORY_ID, "rEnT", null));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        assertTrue(exception.getMessage().contains(
                "category with given name already exists"));
    }

    @Test
    void failedUpdateDoesNotModifyData() throws Exception {
        Path file = tempDir.resolve(CATEGORIES_FILE);
        String before = Files.readString(file);

        assertThrows(BadRequestException.class,
                () -> service.updateCategory(
                        API_KEY, BUDGET_ID, CATEGORY_ID, "123!@#",
                        new BigDecimal(CATEGORY_LIMIT)));

        assertEquals(before, Files.readString(file),
            "Invalid update should not modify categories.json");
    }

    @Test
    void rejectsUpdateForWrongClient() throws Exception {
        Files.writeString(tempDir.resolve("clients.json"),
            """
            [
                {"id": "client-1", "name": "Client One",
                 "apiKey": "client-key"},
                {"id": "client-2", "name": "Client Two",
                 "apiKey": "other-key"}
            ]
            """);

        BudgetServiceException exception = assertThrows(
                BudgetServiceException.class,
                () -> service.updateCategory(
                        "other-key", BUDGET_ID, CATEGORY_ID,
                        CATEGORY_NAME, null));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
    }

}
