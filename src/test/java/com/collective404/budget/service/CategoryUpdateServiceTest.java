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
              "clientName": "Client One"}]
            """);

        Files.writeString(tempDir.resolve("categories.json"),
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

        Files.writeString(tempDir.resolve("purchases.json"), "[]");

        final BudgetDataStore dataStore = new BudgetDataStore(
                new ObjectMapper(), tempDir);

        service = new BudgetService(dataStore);
    }

    @Test
    void updatesExistingCategory() throws Exception {

        BudgetService.CategoryUpdateResult result = service.updateCategory(
            API_KEY,
            "budget-1",
            "category-1",
            "Food",
            new BigDecimal("150.00")
        );

        Category updated = result.category();

        assertEquals("category-1", updated.getId());
        assertEquals("Food", updated.getName());
        assertEquals(new BigDecimal("150.00"), updated.getLimit());
        assertEquals(new BigDecimal("0.00"), result.amountSpent());
        assertEquals(new BigDecimal("150.00"), result.remainingAmount());

        ObjectMapper mapper = new ObjectMapper();

        List<Category> savedCategories = mapper.readValue(
                tempDir.resolve("categories.json").toFile(),
                new TypeReference<List<Category>>() { });

        assertEquals(1, savedCategories.size());
        assertEquals("Food", savedCategories.get(0).getName());
        assertEquals(new BigDecimal("150.00"), savedCategories.get(0).getLimit()
        );
    }

    @Test
    void updatesNameOnly() throws Exception {
        BudgetService.CategoryUpdateResult result = service.updateCategory(
            API_KEY, "budget-1", "category-1", "Food", null);

        Category updated = result.category();
        assertEquals("Food", updated.getName());
        assertEquals(new BigDecimal("200.00"), updated.getLimit());
    }

    @Test
    void updatesLimitOnly() throws Exception {
        BudgetService.CategoryUpdateResult result = service.updateCategory(
            API_KEY, "budget-1", "category-1", null,
                new BigDecimal("150.00"));

        Category updated = result.category();
        assertEquals("Groceries", updated.getName());
        assertEquals(new BigDecimal("150.00"), updated.getLimit());
    }

    @Test
    void rejectsNoUpdateFields() throws Exception {
        BadRequestException exception = assertThrows(
            BadRequestException.class,
            () -> service.updateCategory(
                    API_KEY, "budget-1", "category-1", null, null));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertTrue(exception.getMessage().contains(
            "no update fields provided"));
    }

    @Test
    void rejectsInvalidName() throws Exception {
        BadRequestException exception = assertThrows(
            BadRequestException.class,
            () -> service.updateCategory(
                    API_KEY, "budget-1", "category-1", "123!@#", null));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertTrue(exception.getMessage().contains("invalid category name"));
    }

    @Test
    void rejectsInvalidLimit() throws Exception {
        BadRequestException exception = assertThrows(
            BadRequestException.class,
            () -> service.updateCategory(
                    API_KEY, "budget-1", "category-1", null,
                    new BigDecimal("-50.00")));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertTrue(exception.getMessage().contains("invalid limit"));
    }

    @Test
    void rejectsUnknownCategory() throws Exception {
        BudgetServiceException exception = assertThrows(
            BudgetServiceException.class,
            () -> service.updateCategory(
                    API_KEY, "budget-1", "missing-category",
                    "Food", null));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        assertTrue(exception.getMessage().contains("categoryId not found"));
    }

    @Test
    void rejectsDuplicateName() throws Exception {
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

        BudgetServiceException exception = assertThrows(
                BudgetServiceException.class,
                () -> service.updateCategory(
                        API_KEY, "budget-1", "category-1", "rEnT", null));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        assertTrue(exception.getMessage().contains(
                "category with given name already exists"));
    }
    
    @Test
    void failedUpdateDoesNotModifyData() throws Exception {
        Path file = tempDir.resolve("categories.json");
        String before = Files.readString(file);

        assertThrows(BadRequestException.class,
                () -> service.updateCategory(
                        API_KEY, "budget-1", "category-1", "123!@#",
                        new BigDecimal("150.00")));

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
                        "other-key", "budget-1", "category-1", "Food", null));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
    }

}
