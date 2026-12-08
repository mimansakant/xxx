package com.collective404.budget.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.collective404.budget.dto.PurchaseDeleteResponse;
import com.collective404.budget.dto.PurchaseRequest;
import com.collective404.budget.exception.BadRequestException;
import com.collective404.budget.exception.BudgetServiceException;
import com.collective404.budget.exception.ExceptionType;
import com.collective404.budget.exception.GlobalExceptionHandler;
import com.collective404.budget.model.Purchase;
import com.collective404.budget.service.PurchaseService;

import java.io.IOException;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * HTTP-level tests for the purchase endpoints.
 */
@ExtendWith(MockitoExtension.class)
class PurchaseControllerTest {

    /** Header name for the caller's API key. */
    private static final String API_KEY_HEADER = "X-API-Key";
    /** API key of the client under test. */
    private static final String API_KEY = "client-key";
    /** Query parameter name for the budget id. */
    private static final String BUDGET_PARAM = "budgetId";

    /** Id of the budget under test. */
    private static final String BUDGET_ID =
            "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb";
    /** Id of the category under test. */
    private static final String CATEGORY_ID =
            "cccccccc-cccc-cccc-cccc-cccccccccccc";
    /** Id of the purchase to delete. */
    private static final String PURCHASE_ID =
            "dddddddd-dddd-dddd-dddd-dddddddddddd";
    /** Request path for deleting the purchase under test. */
    private static final String DELETE_PATH = "/purchases/" + PURCHASE_ID;

    /** Mock service used by the controller. */
    @Mock
    private PurchaseService purchaseService;

    /** MockMvc wired to the controller under test. */
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new PurchaseController(purchaseService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private PurchaseDeleteResponse sampleResponse() {
        return new PurchaseDeleteResponse(
                PURCHASE_ID, new BigDecimal("20.00"), CATEGORY_ID,
                new BigDecimal("30.00"), new BigDecimal("70.00"));
    }

    @Test
    void addPurchaseUsesApiKeyHeader() throws Exception {
        final Purchase purchase = new Purchase(
                CATEGORY_ID, PURCHASE_ID, "Lunch",
                new BigDecimal("20.00"), "2026-12-02");
        when(purchaseService.createPurchase(
                any(PurchaseRequest.class), eq(API_KEY), eq("Food")))
                .thenReturn(new PurchaseService.PurchaseCreationResult(
                        purchase));

        final MvcResult result = mockMvc.perform(post("/purchases")
                .header(API_KEY_HEADER, API_KEY)
                .contentType(APPLICATION_JSON)
                .content("{\"budgetId\":\"" + BUDGET_ID
                        + "\",\"name\":\"Lunch\",\"amount\":12.50,"
                        + "\"category\":\"Food\"}")).andReturn();

        assertEquals(201, result.getResponse().getStatus(),
                "a valid API key should authorize purchase creation");
    }

    @Test
    void addPurchaseWithoutApiKeyReturnsBadRequest() throws Exception {
        final MvcResult result = mockMvc.perform(post("/purchases")
                .contentType(APPLICATION_JSON)
                .content("{\"budgetId\":\"" + BUDGET_ID
                        + "\",\"name\":\"Lunch\",\"amount\":12.50,"
                        + "\"category\":\"Food\"}")).andReturn();

        assertEquals(
                "400: Bad request: Missing X-API-Key header",
                result.getResponse().getStatus() + ": "
                        + result.getResponse().getContentAsString(),
                "the response should report the missing API key");
    }

    @Test
    void addPurchaseWithBadFormatReturnsBadRequest() throws Exception {
        final MvcResult result = mockMvc.perform(post("/purchases")
                .contentType(APPLICATION_JSON)
                .content("{\"budgetId\":\""
                        + "\",\"name\":\"Lunch\",\"amount\":12.50,"
                        + "\"category\":\"Food\"}")).andReturn();

        assertEquals(
                "400: Bad request: Invalid purchase request",
                result.getResponse().getStatus() + ": "
                        + result.getResponse().getContentAsString(),
                "Invalid purchase request should return 400");
    }

    @Test
    void addPurchaseWithMalformedJsonReturnsBadRequest() throws Exception {
        final MvcResult result = mockMvc.perform(post("/purchases")
                .contentType(APPLICATION_JSON)
                .content("{")).andReturn();

        assertEquals(
                "400: Bad request: Invalid purchase request",
                result.getResponse().getStatus() + ": "
                        + result.getResponse().getContentAsString(),
                "Invalid purchase request should return 400");
    }

    @Test
    void addPurchaseReturns500WhenDataUnavailable() throws IOException {
        when(purchaseService.createPurchase(any(), any(), any()))
                .thenThrow(new IOException("disk gone"));
        PurchaseController controller = new PurchaseController(purchaseService);
        PurchaseRequest request = new PurchaseRequest();
        request.setBudgetId(BUDGET_ID);
        request.setName("Lunch");
        request.setAmount(BigDecimal.TEN);
        request.setCategory("Food");
        final BudgetServiceException e =
                assertThrows(BudgetServiceException.class,
                        () -> controller.addPurchase(request, API_KEY));

        assertAll(
                () -> assertEquals(HttpStatus.INTERNAL_SERVER_ERROR,
                        e.getStatus(), "status 500"),
                () -> assertTrue(e.getMessage().contains("unavailable"),
                        "unavailable in body"));
    }

    @Test
    void deleteExistingPurchaseReturnsOk() throws Exception {
        when(purchaseService.deletePurchase(
                eq(API_KEY), eq(BUDGET_ID), eq(PURCHASE_ID)))
                .thenReturn(sampleResponse());

        final MvcResult result = mockMvc.perform(delete(DELETE_PATH)
                .header(API_KEY_HEADER, API_KEY)
                .param(BUDGET_PARAM, BUDGET_ID)).andReturn();

        assertEquals(200, result.getResponse().getStatus(),
                "deleting an existing purchase should return 200");
    }

    @Test
    void deleteResponseContainsRecalculatedTotals() throws Exception {
        when(purchaseService.deletePurchase(
                eq(API_KEY), eq(BUDGET_ID), eq(PURCHASE_ID)))
                .thenReturn(sampleResponse());

        final MvcResult result = mockMvc.perform(delete(DELETE_PATH)
                .header(API_KEY_HEADER, API_KEY)
                .param(BUDGET_PARAM, BUDGET_ID)).andReturn();

        assertTrue(result.getResponse().getContentAsString()
                        .contains("amountRemaining"),
                "success body should include the recalculated totals");
    }

    @Test
    void deleteMissingPurchasePropagatesNotFoundException() throws Exception {
        when(purchaseService.deletePurchase(any(), any(), any()))
                .thenThrow(new BudgetServiceException(
                        ExceptionType.NOTFOUND_EX,
                        "Purchase " + PURCHASE_ID + " not found in budget "
                                + BUDGET_ID
                        ));

        final MvcResult result = mockMvc.perform(delete(DELETE_PATH)
                .header(API_KEY_HEADER, API_KEY)
                .param(BUDGET_PARAM, BUDGET_ID)).andReturn();

        assertEquals(404, result.getResponse().getStatus(),
                "deleting an unknown purchase should return 404");
    }

    @Test
    void deletingFromAnotherClientsBudgetReturnsForbidden() throws Exception {
        when(purchaseService.deletePurchase(any(), any(), any()))
                .thenThrow(new BudgetServiceException(
                        ExceptionType.FORBIDDEN_EX,
                        "Client cannot access this budget"
                ));

        final MvcResult result = mockMvc.perform(delete(DELETE_PATH)
                .header(API_KEY_HEADER, API_KEY)
                .param(BUDGET_PARAM, BUDGET_ID)).andReturn();

        assertEquals(
                "403: Forbidden request: Client cannot access this budget",
                result.getResponse().getStatus() + ": "
                        + result.getResponse().getContentAsString(),
                "the response should report the forbidden budget access");
    }

    @Test
    void deleteWithInvalidPurchaseIdReturnsBadRequest() throws Exception {
        final MvcResult result = mockMvc.perform(delete("/purchases/not-a-uuid")
                .header(API_KEY_HEADER, API_KEY)
                .param(BUDGET_PARAM, BUDGET_ID)).andReturn();

        assertEquals(400, result.getResponse().getStatus(),
                "a non-UUID purchase id should return 400");
    }

    @Test
    void deleteWithInvalidApiKeyReturnsBadRequest() throws Exception {
        when(purchaseService.deletePurchase(
                eq("invalid-key"), eq(BUDGET_ID), eq(PURCHASE_ID)))
                .thenThrow(new BadRequestException("Invalid API key"));

        final MvcResult result = mockMvc.perform(delete(DELETE_PATH)
                .header(API_KEY_HEADER, "invalid-key")
                .param(BUDGET_PARAM, BUDGET_ID)).andReturn();

        assertEquals(
                "400: Bad request: Invalid API key",
                result.getResponse().getStatus() + ": "
                        + result.getResponse().getContentAsString(),
                "the response should identify the invalid API key");
    }

    @Test
    void deleteWithoutApiKeyReturnsBadRequest() throws Exception {
        final MvcResult result = mockMvc.perform(delete(DELETE_PATH)
                .param(BUDGET_PARAM, BUDGET_ID)).andReturn();

        assertEquals(
                "400: Bad request: Missing X-API-Key header",
                result.getResponse().getStatus() + ": "
                        + result.getResponse().getContentAsString(),
                "the response should identify the missing API key");
    }

    @Test
    void deletePurchaseReturns500WhenDataUnavailable() throws IOException {
        when(purchaseService.deletePurchase(any(), any(), any()))
                .thenThrow(new IOException("disk gone"));
        PurchaseController controller = new PurchaseController(purchaseService);
        final BudgetServiceException e =
                assertThrows(BudgetServiceException.class,
                        () -> controller.deletePurchase(PURCHASE_ID,
                                BUDGET_ID,
                                API_KEY));

        assertAll(
                () -> assertEquals(HttpStatus.INTERNAL_SERVER_ERROR,
                        e.getStatus(), "status 500"),
                () -> assertTrue(e.getMessage().contains("unavailable"),
                        "unavailable in body"));
    }

    @Test
    void deletePurchaseWithBadBudgetReturns400() {
        PurchaseController controller = new PurchaseController(purchaseService);
        final BadRequestException e =
                assertThrows(BadRequestException.class,
                        () -> controller.deletePurchase(PURCHASE_ID,
                                "bad_budget",
                                API_KEY));

        assertAll(
                () -> assertEquals(HttpStatus.BAD_REQUEST,
                        e.getStatus(), "status 400"),
                () -> assertTrue(e.getMessage().contains("Bad request"),
                        "Bad request in body"));
    }
}
