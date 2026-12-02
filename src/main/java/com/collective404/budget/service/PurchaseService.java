package com.collective404.budget.service;

import com.collective404.budget.dto.PurchaseRequest;
import com.collective404.budget.exception.BudgetServiceException;
import com.collective404.budget.exception.ExceptionType;
import com.collective404.budget.model.Budget;
import com.collective404.budget.model.Category;
import com.collective404.budget.model.Client;
import com.collective404.budget.model.Purchase;
import com.collective404.budget.store.BudgetDataStore;
import com.fasterxml.jackson.core.type.TypeReference;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Business operations for purchases. */
@Service
public final class PurchaseService {

    /**
     * Records the result of a purchase creation operation.
     *
     * @param purchase the created purchase
     */
    public record PurchaseCreationResult(Purchase purchase) { }

    /** Datastore used for JSON persistence. */
    private final BudgetDataStore dataStore;

    /**
     * Creates the purchase service.
     *
     * @param dataStore datastore dependency
     */
    public PurchaseService(final BudgetDataStore dataStore) {
        this.dataStore = dataStore;
    }

    /**
     * Creates a purchase after checking client, budget and category existence.
     * Input validation is performed by the controller's InputValidator call.
     *
     * @param request validated purchase input
     * @param categoryId category requested by the caller
     * @return purchase to persist
     * @throws IOException if reading the datastore fails
     */
    public PurchaseCreationResult createPurchase(
            final PurchaseRequest request,
            final String categoryId) throws IOException {
        final List<Client> clients = dataStore.readList(
                "clients.json", new TypeReference<>() { });
        final Client client = clients.stream()
                .filter(item -> request.getClientId().trim()
                        .equals(item.getId()))
                .findFirst().orElse(null);
        if (client == null) {
            throw new BudgetServiceException(
                    "Client not found", ExceptionType.NOTFOUND_EX);
        }

        final List<Budget> budgets = dataStore.readList(
                "budgets.json", new TypeReference<>() { });
        final Budget budget = budgets.stream()
                .filter(item -> request.getBudgetId().trim()
                        .equals(item.getId()))
                .findFirst().orElse(null);
        if (budget == null) {
            throw new BudgetServiceException(
                    "Budget not found", ExceptionType.NOTFOUND_EX);
        }
        if (!budgetBelongsToClient(budget, client)) {
            throw new BudgetServiceException(
                    "Client cannot access this budget",
                    ExceptionType.FORBIDDEN_EX);
        }

        final String resolvedCategoryId =
                categoryId == null || categoryId.isBlank()
                        ? "Misc" : categoryId.trim();
        final List<Category> categories = dataStore.readList(
                "categories.json", new TypeReference<>() { });
        final Category matchingCategory = categories.stream()
                .filter(category ->
                        request.getBudgetId().trim()
                                .equals(category.getBudgetId())
                        && (resolvedCategoryId.equals(category.getId())
                            || resolvedCategoryId.equalsIgnoreCase(
                                    category.getName())))
                .findFirst().orElse(null);
        if (matchingCategory == null) {
            throw new BudgetServiceException(
                    "Category not found", ExceptionType.NOTFOUND_EX);
        }
        return new PurchaseCreationResult(new Purchase(
                matchingCategory.getId(),
                UUID.randomUUID().toString(),
                request.getName().trim(),
                request.getAmount(),
                LocalDate.now().toString()));
    }

    private boolean budgetBelongsToClient(
            final Budget budget,
            final Client client
    ) {
        final String budgetOwner = budget.getClientName();
        return budgetOwner != null
                && (budgetOwner.equalsIgnoreCase(client.getName())
                    || budgetOwner.equalsIgnoreCase(client.getId()));
    }

    /**
     * Saves a purchase to the datastore.
     *
     * @param purchase purchase to save
     * @throws IOException if accessing the datastore fails
     */
    public void savePurchase(final Purchase purchase) throws IOException {
        dataStore.withExclusiveLock(() -> {
            final List<Purchase> purchases = dataStore.readList(
                    "purchases.json", new TypeReference<>() { });
            purchases.add(purchase);
            dataStore.writeList("purchases.json", purchases);
            return null;
        });
    }
}
