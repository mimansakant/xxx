package com.collective404.budget.controller;

import com.collective404.budget.dto.PurchaseRequest;
import com.collective404.budget.exception.BadRequestException;
import com.collective404.budget.dto.PurchaseDeleteResponse;
import com.collective404.budget.exception.ExceptionType;
import com.collective404.budget.model.Purchase;
import com.collective404.budget.service.PurchaseService;
import com.collective404.budget.validation.InputValidator;
import com.collective404.budget.exception.BudgetServiceException;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST endpoint for recording purchases. */
@RestController
@RequestMapping("/purchases")
public final class PurchaseController {

    /** Service for purchase operations. */
    private final PurchaseService purchaseService;

    /**
     * Creates the controller.
     *
     * @param purchaseService service used for purchases
     */
    public PurchaseController(final PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    /**
     * Records a purchase after validating its input.
     *
     * @param request purchase information
     * @param apiKey the caller's API key
     * @return the newly created purchase
     * @throws BudgetServiceException when the datastore cannot be accessed
     * @throws BadRequestException if the purchase request is invalid
     */
    @PostMapping
    public ResponseEntity<Purchase> addPurchase(
            @RequestBody final PurchaseRequest request,
            @RequestHeader(value = BudgetController.API_KEY_HEADER,
                    required = false)
            final String apiKey
    ) throws BudgetServiceException, BadRequestException {
        try{
            if (!InputValidator.isValidPurchaseRequest(request)) {
                throw new BadRequestException("Invalid purchase request");
            }
        }
        catch (Exception e) {
            throw new BadRequestException("Malformed request");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new BadRequestException(
                    "Missing " + BudgetController.API_KEY_HEADER + " header");
        }

        final PurchaseService.PurchaseCreationResult result;
        final Purchase purchase;
        try {
            result = purchaseService.createPurchase(
                            request, apiKey.trim(), request.getCategory());
            purchase = result.purchase();
        } catch (IOException e) {
            throw new BudgetServiceException(ExceptionType.DATASTORE_EX,
                    "Purchase data is unavailable");
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(purchase);
    }

    /**
     * Deletes a purchase that belongs to the given client and budget.
     *
     * <p>Returns 200 with the recalculated category totals on success, 400 if
     * an ID or API key is missing or malformed, 403 if the client does not
     * own the budget, 404 if the budget or purchase is not found, and 500 if
     * the datastore cannot be read.</p>
     *
     * @param id the id of the purchase to delete
     * @param apiKey the caller's API key
     * @param budgetId the budget the purchase belongs to
     * @return the recalculated totals or an error body
     * @throws BudgetServiceException when the datastore can't be accessed
     * @throws BadRequestException if any portion of the request is
     *          invalid or missing
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePurchase(
            @PathVariable("id") final String id,
            @RequestParam(value = "budgetId", required = false)
            final String budgetId,
            @RequestHeader(
                    value = BudgetController.API_KEY_HEADER,
                    required = false) final String apiKey
    ) throws BudgetServiceException, BadRequestException {
        if (!InputValidator.isValidUuid(budgetId)) {
            throw new BadRequestException("BudgetId must be a valid UUID");
        }
        if (!InputValidator.isValidUuid(id)) {
            throw new BadRequestException("Purchase id must be a valid UUID");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new BadRequestException(
                    "Missing " + BudgetController.API_KEY_HEADER + " header");
        }

        final PurchaseDeleteResponse result;
        try {
            result = purchaseService.deletePurchase(
                    apiKey.trim(), budgetId, id);
        } catch (IOException e) {
            throw new BudgetServiceException(ExceptionType.DATASTORE_EX,
                    "Purchase data is unavailable");
        }
        return ResponseEntity.ok(result);
    }
}
