package com.collective404.budget.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.collective404.budget.exception.BadRequestException;
import com.collective404.budget.exception.BudgetServiceException;
import com.collective404.budget.model.Budget;
import com.collective404.budget.model.Category;
import com.collective404.budget.store.BudgetDataStore;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * File-backed tests for category creation and persistence.
 */
class CategoryServiceTest {

    /** API key used to authenticate category creation. */
    private static final String API_KEY = "api-key-1";
    /** ID of the budget-owning client. */
    private static final String CLIENT_ID = "client-1";
    /** Name of the budget-owning client. */
    private static final String CLIENT_NAME = "Client One";
    /** ID of the test budget. */
    private static final String BUDGET_ID = "budget-1";
    /** Name of the test category. */
    private static final String CATEGORY_NAME = "Groceries";
    /** Name used for category validation tests. */
    private static final String FOOD_CATEGORY_NAME = "Food";
    /** Standard test limit string. */
    private static final String TEST_LIMIT = "20.00";

    /** JSON mapper used to verify persisted data. */
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** Temporary directory used by the file-backed datastore. */
    @TempDir
    private Path tempDir;

    /** Service under test. */
    private BudgetService service;

    @BeforeEach
    void setUp() throws Exception {
        Files.writeString(
                tempDir.resolve("clients.json"),
                "[{\"id\":\"" + CLIENT_ID + "\",\"name\":\""
                + CLIENT_NAME + "\","
                        + "\"apiKey\":\"api-key-1\"}]");
        Files.writeString(
                tempDir.resolve("budgets.json"),
                "[{\"id\":\"budget-1\",\"name\":\"Budget One\","
                        + "\"clientName\":\"Client One\"},"
                        + "{\"id\":\"budget-2\",\"name\":\"Budget Two\","
                        + "\"clientName\":\"Client One\"}]"
        );
        Files.writeString(tempDir.resolve("categories.json"), "[]");
        service = new BudgetService(new BudgetDataStore(objectMapper, tempDir));
    }

    @Test
    void createsAndPersistsCategoryWithValidLimit() throws Exception {
        final BudgetService.CategoryCreationResult result =
                service.createCategory(
                API_KEY, BUDGET_ID, null,
                CATEGORY_NAME, new BigDecimal("23.45"));

        final Category category = result.category();
        assertNotNull(category);
        assertEquals(BUDGET_ID, category.getBudgetId());
        assertEquals(CATEGORY_NAME, category.getName());
        assertEquals(new BigDecimal("23.45"), category.getLimit());
        assertEquals(category.getId(), readCategories().get(0).getId());
    }

    @Test
    void rejectsCaseInsensitiveDuplicateButAllowsSameNameInAnotherBudget()
            throws Exception {
        service.createCategory(
                API_KEY, BUDGET_ID, null,
                CATEGORY_NAME, new BigDecimal(TEST_LIMIT));

        final BudgetServiceException duplicate = assertThrows(
                BudgetServiceException.class,
                () -> service.createCategory(
                        API_KEY, BUDGET_ID, null,
                        "gROCERIES", new BigDecimal("30.00")));
        final BudgetService.CategoryCreationResult otherBudget =
                service.createCategory(
                API_KEY, "budget-2", null,
                "Groceries", new BigDecimal("30.00"));

        assertEquals(409, duplicate.getStatus().value());
        assertTrue(duplicate.getMessage().contains(
                "category with given name already exists"));
        assertNotNull(otherBudget.category());
        assertEquals(2, readCategories().size());
    }

    @Test
    void createsBudgetWhenBudgetIdIsOmitted() throws Exception {
        final BudgetService.CategoryCreationResult result =
                service.createCategory(
                API_KEY, null, "Home", "Utilities",
                new BigDecimal("75.00"));
        final Category category = result.category();
        final List<Budget> savedBudgets = readBudgets();

        assertEquals(3, savedBudgets.size());
        assertTrue(savedBudgets.stream().anyMatch(budget ->
                budget.getId().equals(category.getBudgetId())
                        && "Home".equals(budget.getName())
                                && CLIENT_ID.equals(budget.getClientName())));
        assertEquals("Home", result.budgetName());
        assertEquals(category.getId(), readCategories().get(0).getId());
    }

    @Test
    void rejectsUnknownClientBudgetAndInvalidValues() throws Exception {
        final BudgetServiceException unknownClient = assertThrows(
                BudgetServiceException.class,
                () -> service.createCategory(
                        "missing-client", BUDGET_ID, null, FOOD_CATEGORY_NAME,
                        new BigDecimal(TEST_LIMIT)));
        assertEquals(401, unknownClient.getStatus().value());

        final BudgetServiceException unknownBudget = assertThrows(
                BudgetServiceException.class,
                () -> service.createCategory(
                        API_KEY, "missing-budget", null, FOOD_CATEGORY_NAME,
                        new BigDecimal(TEST_LIMIT)));
        assertEquals(404, unknownBudget.getStatus().value());

        final BudgetServiceException missingApiKey = assertThrows(
                BudgetServiceException.class,
                () -> service.createCategory(
                        null, BUDGET_ID, null, FOOD_CATEGORY_NAME,
                        new BigDecimal(TEST_LIMIT)));
        assertEquals(401, missingApiKey.getStatus().value());

        final BadRequestException invalidName = assertThrows(
                BadRequestException.class,
                () -> service.createCategory(
                        API_KEY, BUDGET_ID, null, "123!@#",
                        new BigDecimal(TEST_LIMIT)));
        assertEquals(400, invalidName.getStatus().value());

        final BadRequestException zeroLimit = assertThrows(
                BadRequestException.class,
                () -> service.createCategory(
                        API_KEY, BUDGET_ID, null, FOOD_CATEGORY_NAME,
                        BigDecimal.ZERO));
        assertEquals(400, zeroLimit.getStatus().value());

        final BadRequestException negativeLimit = assertThrows(
                BadRequestException.class,
                () -> service.createCategory(
                        API_KEY, BUDGET_ID, null, FOOD_CATEGORY_NAME,
                        new BigDecimal("-1.00")));
        assertEquals(400, negativeLimit.getStatus().value());

        final BadRequestException missingBudgetName = assertThrows(
                BadRequestException.class,
                () -> service.createCategory(
                        API_KEY, null, null, FOOD_CATEGORY_NAME,
                        new BigDecimal(TEST_LIMIT)));
        assertEquals(400, missingBudgetName.getStatus().value());
        assertTrue(readCategories().isEmpty());
    }

    @Test
    void rejectsBudgetOwnedByAnotherClientWithoutCreatingCategory()
            throws Exception {
        Files.writeString(
                tempDir.resolve("budgets.json"),
                "[{\"id\":\"budget-1\",\"name\":\"Budget One\","
                        + "\"clientId\":\"another-client\"}]"
        );

        final BudgetServiceException exception = assertThrows(
                BudgetServiceException.class,
                () -> service.createCategory(
                        API_KEY, BUDGET_ID, null,
                        FOOD_CATEGORY_NAME, new BigDecimal(TEST_LIMIT)));

        assertEquals(403, exception.getStatus().value());
        assertTrue(exception.getMessage().contains(
                "budgetId does not belong to this client"));
        assertTrue(readCategories().isEmpty());
    }

    @Test
    void concurrentRequestsForSameCategoryCreateOnlyOne() throws Exception {
        final CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            final Future<BudgetService.CategoryCreationResult> first =
                    executor.submit(() -> {
                start.await();
                return service.createCategory(
                        API_KEY, BUDGET_ID, null, CATEGORY_NAME,
                        new BigDecimal(TEST_LIMIT));
            });
            final Future<BudgetService.CategoryCreationResult> second =
                    executor.submit(() -> {
                start.await();
                return service.createCategory(
                        API_KEY, "budget-1", null, "groceries",
                        new BigDecimal("25.00"));
            });

            start.countDown();
            int successes = 0;
            int conflicts = 0;
            for (final Future<BudgetService.CategoryCreationResult> result
                    : List.of(first, second)) {
                try {
                    assertNotNull(result.get());
                    successes++;
                } catch (ExecutionException exception) {
                    assertTrue(exception.getCause()
                            instanceof BudgetServiceException);
                    assertEquals(409, ((BudgetServiceException)
                            exception.getCause()).getStatus().value());
                    conflicts++;
                }
            }
            assertEquals(1, successes);
            assertEquals(1, conflicts);
            assertEquals(1, readCategories().size());
        }
    }

    private List<Category> readCategories() throws Exception {
        return objectMapper.readValue(
                tempDir.resolve("categories.json").toFile(),
                new TypeReference<>() { }
        );
    }

    private List<Budget> readBudgets() throws Exception {
        return objectMapper.readValue(
                tempDir.resolve("budgets.json").toFile(),
                new TypeReference<>() { }
        );
    }
}
