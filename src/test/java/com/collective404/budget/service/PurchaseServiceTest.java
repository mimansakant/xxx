package com.collective404.budget.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import com.collective404.budget.dto.PurchaseDeleteResponse;
import com.collective404.budget.dto.PurchaseRequest;
import com.collective404.budget.exception.BadRequestException;
import com.collective404.budget.exception.BudgetServiceException;
import com.collective404.budget.model.Budget;
import com.collective404.budget.model.Category;
import com.collective404.budget.model.Client;
import com.collective404.budget.model.Purchase;
import com.collective404.budget.store.BudgetDataStore;
import com.collective404.budget.store.BudgetDataStore.DataStoreOperation;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

/**
 * Tests for purchase creation, authorization, and deletion.
 */
@ExtendWith(MockitoExtension.class)
class PurchaseServiceTest {

    /** Clients data file name. */
    private static final String CLIENTS_FILE = "clients.json";
    /** Budgets data file name. */
    private static final String BUDGETS_FILE = "budgets.json";
    /** Categories data file name. */
    private static final String CATEGORIES_FILE = "categories.json";
    /** Purchases data file name. */
    private static final String PURCHASES_FILE = "purchases.json";

    /** Id of the client under test. */
    private static final String CLIENT_ID =
            "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
    /** API key of the client under test. */
    private static final String API_KEY = "client-key";
    /** Name of the client under test. */
    private static final String CLIENT_NAME = "Client One";
    /** Id of a different client. */
    private static final String OTHER_CLIENT_ID =
            "12121212-1212-1212-1212-121212121212";
    /** Id of the budget under test. */
    private static final String BUDGET_ID =
            "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
    /** Id of a different budget. */
    private static final String OTHER_BUDGET_ID =
            "ffffffff-ffff-ffff-ffff-ffffffffffff";
    /** Id of the category under test. */
    private static final String CATEGORY_ID =
            "cccccccc-cccc-cccc-cccc-cccccccccccc";
    /** Id of the purchase to delete. */
    private static final String PURCHASE_ID =
            "dddddddd-dddd-dddd-dddd-dddddddddddd";
    /** Id of another purchase kept after deletion. */
    private static final String OTHER_PURCHASE_ID =
            "eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee";
    /** Id that matches no stored purchase. */
    private static final String MISSING_ID =
            "00000000-0000-0000-0000-000000000000";
    /** Fixed purchase date used in fixtures. */
    private static final String DATE = "2026-10-01";
    /** Amount used by purchase creation cases. */
    private static final BigDecimal PURCHASE_AMOUNT =
            new BigDecimal("12.50");

    /** Mock datastore used by the service. */
    @Mock
    private BudgetDataStore dataStore;

    /** Service under test. */
    private PurchaseService service;

    @BeforeEach
    void setUp() throws IOException {
        service = new PurchaseService(dataStore);
        lenient().when(dataStore.withExclusiveLock(any())).thenAnswer(
                invocation -> invocation
                        .<DataStoreOperation<?>>getArgument(0).execute());
    }

    private Category foodCategory() {
        return new Category(
                BUDGET_ID, CATEGORY_ID, "Food", new BigDecimal("100.00"));
    }

    private Purchase purchase(final String id, final String amount) {
        return new Purchase(
                CATEGORY_ID, id, "Snacks", new BigDecimal(amount), DATE);
    }

    private List<Purchase> twoPurchases() {
        final List<Purchase> purchases = new ArrayList<>();
        purchases.add(purchase(PURCHASE_ID, "20.00"));
        purchases.add(purchase(OTHER_PURCHASE_ID, "30.00"));
        return purchases;
    }

    private void stubClient() throws IOException {
        doReturn(List.of(new Client(CLIENT_ID, CLIENT_NAME, "client-key")))
                .when(dataStore).readList(eq(CLIENTS_FILE), any());
    }

    private void stubBudgetOwnedBy(final String owner) throws IOException {
        doReturn(List.of(new Budget(BUDGET_ID, "Main", owner)))
                .when(dataStore).readList(eq(BUDGETS_FILE), any());
    }

    private void stubPurchases(final List<Purchase> purchases)
            throws IOException {
        doReturn(purchases)
                .when(dataStore).readList(eq(PURCHASES_FILE), any());
    }

    private void stubCategory() throws IOException {
        doReturn(List.of(foodCategory()))
                .when(dataStore).readList(eq(CATEGORIES_FILE), any());
    }

    @Test
    void deleteReturnsRecalculatedSpent() throws IOException {
        stubClient();
        stubBudgetOwnedBy(CLIENT_ID);
        stubPurchases(twoPurchases());
        stubCategory();

        final PurchaseDeleteResponse result =
                service.deletePurchase(API_KEY, BUDGET_ID, PURCHASE_ID);

        assertEquals(new BigDecimal("30.00"), result.amountSpent(),
                "spent should be the sum of the remaining purchases");
    }

    @Test
    void deleteReturnsRecalculatedRemaining() throws IOException {
        stubClient();
        stubBudgetOwnedBy(CLIENT_ID);
        stubPurchases(twoPurchases());
        stubCategory();

        final PurchaseDeleteResponse result =
                service.deletePurchase(API_KEY, BUDGET_ID, PURCHASE_ID);

        assertEquals(new BigDecimal("70.00"), result.amountRemaining(),
                "remaining should be the limit minus the recalculated spent");
    }

    @Test
    void deleteReturnsDeletedPurchaseId() throws IOException {
        stubClient();
        stubBudgetOwnedBy(CLIENT_ID);
        stubPurchases(twoPurchases());
        stubCategory();

        final PurchaseDeleteResponse result =
                service.deletePurchase(API_KEY, BUDGET_ID, PURCHASE_ID);

        assertEquals(PURCHASE_ID, result.purchaseId(),
                "response should echo the deleted purchase id");
    }

    @Test
    void deletePersistsRemovalOfThePurchase() throws IOException {
        stubClient();
        stubBudgetOwnedBy(CLIENT_ID);
        stubCategory();
        final List<Purchase> purchases = twoPurchases();
        stubPurchases(purchases);

        service.deletePurchase(API_KEY, BUDGET_ID, PURCHASE_ID);

        final boolean stillPresent = purchases.stream()
                .anyMatch(p -> PURCHASE_ID.equals(p.getId()));
        assertFalse(stillPresent,
                "the deleted purchase should no longer be persisted");
    }

    @Test
    void deleteWithUnknownApiKeyThrowsBadRequest() throws IOException {
        doReturn(List.of())
                .when(dataStore).readList(eq(CLIENTS_FILE), any());

        final BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> service.deletePurchase(
                        "unknown-key", BUDGET_ID, PURCHASE_ID));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus(),
                "an unknown API key should return 400");
    }

    @Test
    void deleteWithMissingApiKeyThrowsBadRequest() throws IOException {
        final BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> service.deletePurchase(
                        null, BUDGET_ID, PURCHASE_ID));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus(),
                "a missing API key should return 400");
    }

    @Test
    void deleteBudgetOwnedByAnotherClientThrowsForbidden()
            throws IOException {
        stubClient();
        stubBudgetOwnedBy(OTHER_CLIENT_ID);

        assertDeleteFailure(
                PURCHASE_ID,
                HttpStatus.FORBIDDEN,
                "Forbidden request: Client cannot access this budget");
    }

    @Test
    void deleteUnknownBudgetThrowsNotFound() throws IOException {
        stubClient();
        doReturn(List.of())
                .when(dataStore).readList(eq(BUDGETS_FILE), any());

        assertDeleteFailure(
                PURCHASE_ID,
                HttpStatus.NOT_FOUND,
                "Not found: Budget not found");
    }

    @Test
    void deleteUnknownPurchaseThrowsNotFound() throws IOException {
        stubClient();
        stubBudgetOwnedBy(CLIENT_ID);
        stubPurchases(twoPurchases());

        assertDeleteFailure(
                MISSING_ID,
                HttpStatus.NOT_FOUND,
                "Not found: Purchase " + MISSING_ID
                        + " not found in budget " + BUDGET_ID);
    }

    @Test
    void deletePurchaseInDifferentBudgetThrowsNotFound() throws IOException {
        stubClient();
        stubBudgetOwnedBy(CLIENT_ID);
        stubPurchases(twoPurchases());
        doReturn(List.of(new Category(
                OTHER_BUDGET_ID, CATEGORY_ID, "Food",
                new BigDecimal("100.00"))))
                .when(dataStore).readList(eq(CATEGORIES_FILE), any());

        assertDeleteFailure(
                PURCHASE_ID,
                HttpStatus.NOT_FOUND,
                "Not found: Purchase category not found in this budget");
    }

    private void assertDeleteFailure(
            final String purchaseId,
            final HttpStatus expectedStatus,
            final String expectedMessage) throws IOException {
        final BudgetServiceException exception = assertThrows(
                BudgetServiceException.class,
                () -> service.deletePurchase(
                        API_KEY, BUDGET_ID, purchaseId));

        assertEquals(expectedStatus, exception.getStatus(),
                "the failure should use the expected HTTP status");
        assertEquals(expectedMessage, exception.getMessage(),
                "the failure should describe the specific cause");
    }

    @Test
    void rejectsOtherClientsBudget() throws IOException {
        final PurchaseService purchaseService =
                serviceWithBudgetOwner("other-client", false);
        assertThrows(BudgetServiceException.class,
                () -> purchaseService.createPurchase(
                        request(), API_KEY, CATEGORY_ID),
                "A client must not add purchases to another client's budget");
    }

    @Test
    void createWithUnknownApiKeyThrowsBadRequest() throws IOException {
        doReturn(List.of(new Client(CLIENT_ID, CLIENT_NAME, API_KEY)))
                .when(dataStore).readList(eq(CLIENTS_FILE), any());
        final BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> service.createPurchase(
                        request(), "invalid-key", CATEGORY_ID));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus(),
                "an invalid API key should return 400");
    }

    @Test
    void createWithUnknownBudgetThrowsNotFound() throws IOException {
        doReturn(List.of(new Client(CLIENT_ID, CLIENT_NAME, API_KEY)))
                .when(dataStore).readList(eq(CLIENTS_FILE), any());
        PurchaseRequest request = new PurchaseRequest();
        request.setBudgetId("unknown-budget");
        request.setName("Lunch");
        request.setAmount(PURCHASE_AMOUNT);
        request.setCategory(CATEGORY_ID);

        final BudgetServiceException exception = assertThrows(
                BudgetServiceException.class,
                () -> service.createPurchase(
                        request, API_KEY, CATEGORY_ID));
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus(),
                "an unknown budget should return 404");
    }

    @Test
    void createWithUnknownCategoryThrowsNotFound() throws IOException {
        doReturn(List.of(new Client(CLIENT_ID, CLIENT_NAME, API_KEY)))
                .when(dataStore).readList(eq(CLIENTS_FILE), any());
        PurchaseRequest request = new PurchaseRequest();
        request.setBudgetId(BUDGET_ID);
        request.setName("Lunch");
        request.setAmount(PURCHASE_AMOUNT);
        request.setCategory("unknown-category");

        final BudgetServiceException exception = assertThrows(
                BudgetServiceException.class,
                () -> service.createPurchase(
                        request, API_KEY, "unknown-category"));
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus(),
                "an unknown category should return 404");
    }

    @Test
    void rejectsOtherClientsBudgetWithForbiddenStatus() throws IOException {
        final PurchaseService purchaseService =
                serviceWithBudgetOwner("other-client", false);
        assertEquals(HttpStatus.FORBIDDEN,
                statusWhenCreatingPurchase(purchaseService),
                "Unauthorized budget access must be forbidden");
    }

    @Test
    void ownerPurchaseHasExpectedCategory() throws IOException {
        final PurchaseService purchaseService =
                serviceWithBudgetOwner(CLIENT_NAME, true);
        final Purchase created = purchaseService.createPurchase(
                request(), API_KEY, CATEGORY_ID).purchase();
        assertEquals(CATEGORY_ID, created.getCategoryId(),
                "The purchase must use the requested category");
    }

    @Test
    void ownerPurchaseHasExpectedAmount() throws IOException {
        final PurchaseService purchaseService =
                serviceWithBudgetOwner(CLIENT_NAME, true);
        final Purchase created = purchaseService.createPurchase(
                request(), API_KEY, CATEGORY_ID).purchase();
        assertEquals(PURCHASE_AMOUNT, created.getAmount(),
                "The purchase must keep the requested amount");
    }

    @Test
    void ownerPurchaseIsPersisted() throws IOException {
        final BudgetDataStore store = org.mockito.Mockito.mock(
                BudgetDataStore.class);
        lenient().when(store.withExclusiveLock(any())).thenAnswer(
                invocation -> invocation
                        .<DataStoreOperation<?>>getArgument(0).execute());
        when(store.readList(eq(CLIENTS_FILE), any())).thenReturn(
                List.of(new Client(CLIENT_ID, CLIENT_NAME, API_KEY)));
        when(store.readList(eq(BUDGETS_FILE), any())).thenReturn(
                List.of(new Budget(BUDGET_ID, "Budget", CLIENT_NAME)));
        when(store.readList(eq(CATEGORIES_FILE), any())).thenReturn(
                List.of(foodCategory()));
        when(store.readList(eq(PURCHASES_FILE), any())).thenReturn(
                new ArrayList<>());
        final PurchaseService purchaseService =
                new PurchaseService(store);

        final Purchase created = purchaseService.createPurchase(
                request(), API_KEY, CATEGORY_ID).purchase();

        verify(store).writeList(
                eq(PURCHASES_FILE),
                argThat(purchases -> {
                    if (purchases == null || purchases.size() != 1) {
                        return false;
                    }
                    final Object persisted = purchases.get(0);
                    return persisted instanceof Purchase purchase
                            && purchase.getId().equals(created.getId());
                }));
    }

    private HttpStatus statusWhenCreatingPurchase(
            final PurchaseService purchaseService) throws IOException {
        try {
            purchaseService.createPurchase(
                    request(), API_KEY, CATEGORY_ID);
            return HttpStatus.CREATED;
        } catch (BudgetServiceException exception) {
            return exception.getStatus();
        }
    }

    private PurchaseService serviceWithBudgetOwner(
            final String owner,
            final boolean includeCategory) throws IOException {
        final BudgetDataStore store = org.mockito.Mockito.mock(
                BudgetDataStore.class);
        when(store.readList(eq(CLIENTS_FILE), any())).thenReturn(
                List.of(new Client(CLIENT_ID, CLIENT_NAME, API_KEY)));
        when(store.readList(eq(BUDGETS_FILE), any())).thenReturn(
                List.of(new Budget(BUDGET_ID, "Budget", owner)));
        if (includeCategory) {
            when(store.readList(eq(CATEGORIES_FILE), any())).thenReturn(
                    List.of(foodCategory()));
            when(store.readList(eq(PURCHASES_FILE), any())).thenReturn(
                    new ArrayList<>());
        }
        lenient().when(store.withExclusiveLock(any())).thenAnswer(
                invocation -> invocation
                        .<DataStoreOperation<?>>getArgument(0).execute());
        return new PurchaseService(store);
    }

    private PurchaseRequest request() {
        final PurchaseRequest request = new PurchaseRequest();
        request.setBudgetId(BUDGET_ID);
        request.setName("Lunch");
        request.setAmount(PURCHASE_AMOUNT);
        request.setCategory(CATEGORY_ID);
        return request;
    }
}
