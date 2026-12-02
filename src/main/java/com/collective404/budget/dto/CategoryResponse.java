
package com.collective404.budget.dto;

import com.collective404.budget.model.Category;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Response body for a budget category.
 */
public final class CategoryResponse {

    /** The category ID. */
    private String id;
    /** The ID of the budget containing the category. */
    private String budgetId;
    /** The category name. */
    private String name;
    /** The name of the budget containing the category. */
    private String budgetName;
    /** The category spending limit. */
    private BigDecimal limit;
    /** The total spent in the category. */
    private BigDecimal amountSpent;
    /** The unspent amount remaining in the category. */
    private BigDecimal remainingAmount;

    /** Creates an empty response for JSON deserialization. */
    public CategoryResponse() {
        // This constructor is intentionally left empty.
    }

    /**
     * Creates a category response.
     *
     * @param id the category ID
     * @param budgetId the ID of the budget containing the category
     * @param name the category name
     * @param budgetName the name of the budget containing the category
     * @param limit the category spending limit
     * @param amountSpent the total spent in the category
     * @param remainingAmount the unspent amount remaining
     */
    public CategoryResponse(
            final String id,
            final String budgetId,
            final String name,
            final String budgetName,
            final BigDecimal limit,
            final BigDecimal amountSpent,
            final BigDecimal remainingAmount
    ) {
        this.id = id;
        this.budgetId = budgetId;
        this.name = name;
        this.budgetName = budgetName;
        this.limit = limit;
        this.amountSpent = amountSpent;
        this.remainingAmount = remainingAmount;
    }

    /**
     * Creates the initial response for a newly created category.
     *
     * @param category the created category
     * @param budgetName the name of the budget containing the category
     * @return the response with no spending recorded yet
     */
    public static CategoryResponse from(
            final Category category, final String budgetName) {
        Objects.requireNonNull(category, "category must not be null");
        final BigDecimal initialAmountSpent = BigDecimal.ZERO.setScale(2);
        return new CategoryResponse(
            category.getId(),
            category.getBudgetId(),
            category.getName(),
            budgetName,
            category.getLimit(),
            initialAmountSpent,
            category.getLimit().subtract(initialAmountSpent)
        );
    }

    /** @return the category ID */
    public String getId() {
        return id;
    }

    /** @param id the category ID */
    public void setId(final String id) {
        this.id = id;
    }

    /** @return the ID of the budget containing the category */
    public String getBudgetId() {
        return budgetId;
    }

    /** @param budgetId the ID of the budget containing the category */
    public void setBudgetId(final String budgetId) {
        this.budgetId = budgetId;
    }

    /** @return the category name */
    public String getName() {
        return name;
    }

    /** @param name the category name */
    public void setName(final String name) {
        this.name = name;
    }

    /** @return the name of the budget containing the category */
    public String getBudgetName() {
        return budgetName;
    }

    /** @param budgetName the name of the budget containing the category */
    public void setBudgetName(final String budgetName) {
        this.budgetName = budgetName;
    }

    /** @return the category spending limit */
    public BigDecimal getLimit() {
        return limit;
    }

    /** @param limit the category spending limit */
    public void setLimit(final BigDecimal limit) {
        this.limit = limit;
    }

    /** @return the total spent in the category */
    public BigDecimal getAmountSpent() {
        return amountSpent;
    }

    /** @param amountSpent the total spent in the category */
    public void setAmountSpent(final BigDecimal amountSpent) {
        this.amountSpent = amountSpent;
    }

    /** @return the unspent amount remaining */
    public BigDecimal getRemainingAmount() {
        return remainingAmount;
    }

    /** @param remainingAmount the unspent amount remaining */
    public void setRemainingAmount(final BigDecimal remainingAmount) {
        this.remainingAmount = remainingAmount;
    }
}
