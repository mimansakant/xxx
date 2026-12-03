package com.collective404.budget.dto;

import java.math.BigDecimal;

/**
 * Response body returned when a purchase is deleted.
 *
 * @param purchaseId the id of the purchase that was deleted
 * @param amount the amount of the purchase that was deleted
 * @param categoryId the id of the category the purchase belonged to
 * @param amountSpent the category's amount spent after the deletion
 * @param amountRemaining the category's amount remaining after the deletion
 */
public record PurchaseDeleteResponse(
        String purchaseId,
        BigDecimal amount,
        String categoryId,
        BigDecimal amountSpent,
        BigDecimal amountRemaining) { }
