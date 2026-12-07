package com.collective404.budget.controller;

import com.collective404.budget.exception.BudgetServiceException;
import com.collective404.budget.exception.ExceptionType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.collective404.budget.dto.CategoryRequest;
import com.collective404.budget.dto.CategoryResponse;
import com.collective404.budget.model.Category;
import com.collective404.budget.service.BudgetReportResult;
import com.collective404.budget.service.BudgetService;
import com.collective404.budget.dto.CategoryUpdateRequest;
import com.collective404.budget.validation.InputValidator;
import com.collective404.budget.exception.BadRequestException;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for the BudgetService API.
 */
@RestController
@CrossOrigin(
    origins = "http://localhost:5500",
    allowedHeaders = {"X-API-Key", "Content-Type"},
    methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PATCH}
)
public class BudgetController {

    /** Header that carries the caller's API key. */
    static final String API_KEY_HEADER = "X-API-Key";

    /** the service. */
    private final BudgetService budgetService;

    /**
     * The api controller constructor.
     *
     * @param budgetService the budgetAPIService
     */
    public BudgetController(
        final BudgetService budgetService
    ) {
        this.budgetService = budgetService;
    }

    /**
     * Creates a category, optionally in an existing budget
     * owned by the client.
     *
     * @param categoryRequest the category and budget details
     * @param apiKey the caller's API key, resolved by the service against the
     *               budget owner's client record
     * @return the created category or an error response
     * @throws BudgetServiceException if the data files can't be accessed
     * @throws BadRequestException if the body is missing the request
     */
    @PostMapping("/budget/category")
    public ResponseEntity<?> createCategory(
        @RequestBody final CategoryRequest categoryRequest,
        @RequestHeader(value = API_KEY_HEADER, required = false)
        final String apiKey
    ) throws BadRequestException, BudgetServiceException {
        if (categoryRequest == null) {
            throw new BadRequestException("Missing required value");
        }

        final BudgetService.CategoryCreationResult result;
        try {
            result =
                    budgetService.createCategory(
                            apiKey == null ? null : apiKey.trim(),
                            categoryRequest.getBudgetId(),
                            categoryRequest.getBudgetName(),
                            categoryRequest.getName(),
                            categoryRequest.getLimit()
                    );
        } catch (IOException e) {
            throw new BudgetServiceException(ExceptionType.DATASTORE_EX,
                    "Budget data is unavailable");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
        .body(CategoryResponse.from(result.category(), result.budgetName()));
    }

    /**
     * Returns the spending report for one budget. The caller identifies itself
     * with its API key in the X-API-Key header and can only see its own
     * budgets.
     *
     * <p>200 with the report, 400 if the ID isn't a UUID, 401 if the API key is
     * missing or unknown, 403 if the budget belongs to another client, 404 if
     * no budget has that ID, and 500 if the data files can't be read.
     *
     * @param budgetId the budget ID
     * @param apiKey the caller's API key
     * @return the report or an error body
     * @throws BudgetServiceException if the data files can't be accessed
     *          or the API key is not valid
     * @throws BadRequestException if the request is missing necessary
     *          information
     */
    @GetMapping("/budget/{budgetId}")
    public ResponseEntity<?> getBudgetReport(
        @PathVariable("budgetId") final String budgetId,
        @RequestHeader(value = API_KEY_HEADER, required = false)
        final String apiKey
    ) throws BudgetServiceException, BadRequestException {
        if (!InputValidator.isValidUuid(budgetId)) {
            throw new BadRequestException("Budget ID must be a valid UUID");
        }
        if (apiKey == null || apiKey.isBlank()) {
            throw new BudgetServiceException(ExceptionType.UNAUTHORIZED_EX,
                    "Missing " + API_KEY_HEADER + " header");
        }
        try {
            final BudgetReportResult result =
                budgetService.getBudgetReport(budgetId, apiKey.trim());
            if (result.isOk()) {
                return ResponseEntity.ok(result.report());
            }
            return error(HttpStatus.valueOf(result.status()), result.reason());
        } catch (IOException e) {
            throw new BudgetServiceException(ExceptionType.DATASTORE_EX,
                    "Budget data is unavailable");
        }
    }

    /**
     * Builds an error response in the agreed shape:
     * status number plus a reason string.
     *
     * @param status the HTTP status
     * @param reason why the request failed
     * @return the error response
     */
    static ResponseEntity<Map<String, Object>> error(
        final HttpStatus status, final String reason) {
        return ResponseEntity.status(status)
        .body(Map.of("status", status.value(), "reason", reason));
    }

    /**
     * Updates an existing budget category.
     *
     * @param request the category update request
     * @param apiKey the caller's API key, resolved by the service against the
     *               budget owner's client record
     * @return the updated category or error response
     * @throws BudgetServiceException if a datastore operation fails
     * @throws BadRequestException if necessary values are missing
     */
    @PatchMapping("/budget/category")
    public ResponseEntity<?> updateCategory(
            @RequestBody final CategoryUpdateRequest request,
            @RequestHeader(value = API_KEY_HEADER, required = false)
            final String apiKey
    )throws BadRequestException, BudgetServiceException {

        if (request == null) {
            throw new BadRequestException("Missing required value");
        }

        final BudgetService.CategoryUpdateResult result;
        try {
            result =
                    budgetService.updateCategory(
                            apiKey == null ? null : apiKey.trim(),
                            request.getBudgetId(),
                            request.getCategoryId(),
                            request.getName(),
                            request.getLimit());
        } catch (IOException e) {
            throw new BudgetServiceException(ExceptionType.DATASTORE_EX,
                    "Budget data store is unavailable");
        } catch (BadRequestException | BudgetServiceException e) {
            throw e;
        }

        final Category category = result.category();
        final Map<String, Object> response = new HashMap<>();
        response.put("id", category.getId());
        response.put("name", category.getName());
        response.put("limit", category.getLimit());
        response.put("amountSpent", result.amountSpent());
        response.put("remainingAmount", result.remainingAmount());

        return ResponseEntity.ok(response);
    }
}
