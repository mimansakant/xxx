package com.collective404.bankclient.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class BudgetApiClientTest {

    private MockRestServiceServer server;
    private BudgetApiClient api;

    @BeforeEach
    void setUp() {
        final RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        api = new BudgetApiClient(
                builder.build(), "http://localhost:8080", "test-key");
    }

    @Test
    void updateCategoryUsesApiKeyAndNoClientId() {
        server.expect(requestTo("http://localhost:8080/budget/category"))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(header("X-API-Key", "test-key"))
                .andExpect(content().json("""
                        {
                          "budgetId": "budget-1",
                          "categoryId": "category-1",
                          "name": "Food",
                          "limit": 120.00
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "id": "category-1",
                          "name": "Food",
                          "limit": 120.00,
                          "amountSpent": 25.00,
                          "remainingAmount": 95.00
                        }
                        """, MediaType.APPLICATION_JSON));

        final BudgetApiClient.ServiceCategoryUpdate result =
                api.updateCategory(
                        "budget-1", "category-1", "Food",
                        new BigDecimal("120.00"));

        assertEquals("category-1", result.id());
        server.verify();
    }

    @Test
    void createPurchaseUsesApiKeyAndNoClientId() {
        server.expect(requestTo("http://localhost:8080/purchases"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-API-Key", "test-key"))
                .andExpect(content().json("""
                        {
                          "budgetId": "budget-1",
                          "name": "Coffee",
                          "amount": 4.50,
                          "category": "Food"
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "id": "purchase-1",
                          "categoryId": "category-1",
                          "name": "Coffee",
                          "amount": 4.50,
                          "date": "2026-12-02"
                        }
                        """, MediaType.APPLICATION_JSON));

        final BudgetApiClient.ServicePurchase result =
                api.createPurchase(
                        "budget-1", "Coffee",
                        new BigDecimal("4.50"), "Food");

        assertEquals("purchase-1", result.id());
        server.verify();
    }

    @Test
    void deletePurchaseUsesApiKeyAndBudgetId() {
        server.expect(requestTo(
                        "http://localhost:8080/purchases/purchase-1"
                                + "?budgetId=budget-1"))
                .andExpect(method(HttpMethod.DELETE))
                .andExpect(header("X-API-Key", "test-key"))
                .andRespond(withSuccess("""
                        {
                          "purchaseId": "purchase-1",
                          "amount": 4.50,
                          "categoryId": "category-1",
                          "amountSpent": 20.50,
                          "amountRemaining": 99.50
                        }
                        """, MediaType.APPLICATION_JSON));

        final BudgetApiClient.ServicePurchaseDelete result =
                api.deletePurchase("purchase-1", "budget-1");

        assertEquals("purchase-1", result.purchaseId());
        server.verify();
    }
}
