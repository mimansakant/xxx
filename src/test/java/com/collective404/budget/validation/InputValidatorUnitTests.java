package com.collective404.budget.validation;

import com.collective404.budget.dto.PurchaseRequest;
import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertAll;


/** Unit tests for input validation. */
final class InputValidatorUnitTests {

    /** Sample valid UUID for use in testing isValidUuid. */
    private static final String BUDGET_ID =
            "11111111-1111-1111-1111-111111111111";


    /**
     * Check that isValidUuid returns true for Strings representing
     * valid UUIDs, and false for other Strings, including null and empty.
     */
    @Test
    void uuidCheckRejectsBadInput() {
        String testID = UUID.randomUUID().toString();
        assertAll(
                "isValidUuid should accept String representations of valid "
                + "UUIDs and reject all other strings",
                () -> assertTrue(InputValidator.isValidUuid(BUDGET_ID)),
                () -> assertTrue(InputValidator.isValidUuid(testID)),
                () -> assertFalse(InputValidator.isValidUuid(null)),
                () -> assertFalse(InputValidator.isValidUuid("  ")),
                () -> assertFalse(InputValidator.isValidUuid("")),
                () -> assertFalse(InputValidator.isValidUuid("1-1-1-1-1")));
    }

    /**
     * Checks that isValidLimit returns false for Strings with more than 2
     * decimal places, that are numbers less than or equal to zero, and
     * that are not numerical values; and returns true for Strings that
     * represent numerical values with up to 2 decimal places greater than
     * zero.
     */
    @Test
    void isValidLimitCorrectness() {
        assertAll(
                () -> assertTrue(InputValidator.isValidLimit("100")),
                () -> assertTrue(InputValidator.isValidLimit("1.25")),
                () -> assertTrue(InputValidator.isValidLimit(".25")),
                () -> assertTrue(InputValidator.isValidLimit("0.01")),
                () -> assertFalse(InputValidator.isValidLimit("1,000")),
                () -> assertFalse(InputValidator.isValidLimit("10.250")),
                () -> assertFalse(InputValidator.isValidLimit("twenty")),
                () -> assertFalse(InputValidator.isValidLimit("-10")),
                () -> assertFalse(InputValidator.isValidLimit("0")),
                () -> assertFalse(InputValidator.isValidLimit("-.01")),
                () -> assertFalse(InputValidator.isValidLimit("-0.001")),
                () -> assertFalse(InputValidator.isValidLimit(".125")),
                () -> assertFalse(InputValidator.isValidLimit("0.003"))
        );
    }

    /**
     * Checks that isValidAmount returns false for BigDecimals with more than
     * 2 decimal places or are less than or equal to zero, and returns true
     * for BigDecimals that have up to 2 decimal places and are greater than
     * zero.
     */
    @Test
    void isValidAmountCorrectness() {
        assertAll(
                () -> assertTrue(InputValidator
                        .isValidAmount(BigDecimal.valueOf(100))),
                () -> assertTrue(InputValidator
                        .isValidAmount(BigDecimal.valueOf(1.25))),
                () -> assertTrue(InputValidator
                        .isValidAmount(BigDecimal.valueOf(.25))),
                () -> assertTrue(InputValidator
                        .isValidAmount(BigDecimal.valueOf(.01))),
                () -> assertTrue(InputValidator
                        .isValidAmount(BigDecimal.valueOf(1000))),
                () -> assertFalse(InputValidator
                        .isValidAmount(BigDecimal.valueOf(1, 3))),
                () -> assertFalse(InputValidator
                        .isValidAmount(BigDecimal.valueOf(10.125))),
                () -> assertFalse(InputValidator
                        .isValidAmount(BigDecimal.valueOf(-10))),
                () -> assertFalse(InputValidator
                        .isValidAmount(BigDecimal.ZERO)),
                () -> assertFalse(InputValidator
                        .isValidAmount(BigDecimal.valueOf(0.003))),
                () -> assertFalse(InputValidator
                        .isValidAmount(BigDecimal.valueOf(-.01))),
                () -> assertFalse(InputValidator
                        .isValidAmount(BigDecimal.valueOf(-1.625))),
                () -> assertFalse(InputValidator
                        .isValidAmount(BigDecimal.valueOf(-0.000001))),
                () -> assertFalse(InputValidator.isValidAmount(null))
                );
    }

    /** Checks that zero purchase amounts are rejected. */
    @Test
    void rejectsZeroPurchaseAmount() {
        final PurchaseRequest request = validRequest();
        request.setAmount(BigDecimal.ZERO);
        assertFalse(InputValidator.isValidPurchaseRequest(request),
                "A purchase amount must be positive");
    }

    /** Checks that amounts with too many decimal places are rejected. */
    @Test
    void rejectsPurchaseAmountWithThreeDecimals() {
        final PurchaseRequest request = validRequest();
        request.setAmount(new BigDecimal("1.001"));
        assertFalse(InputValidator.isValidPurchaseRequest(request),
                "A purchase amount must have no more than two decimals");
    }

    /** Checks that required fields are enforced. */
    @Test
    void rejectsMissingRequiredFields() {
        final PurchaseRequest request = validRequest();
        request.setBudgetId(" ");
        assertFalse(InputValidator.isValidPurchaseRequest(request),
                "A blank budget ID must be rejected");
    }

    /** Checks that normal payloads are accepted. */
    @Test
    void acceptsValidPurchase() {
        assertTrue(InputValidator.isValidPurchaseRequest(validRequest()),
                "A complete valid purchase request must be accepted");
    }

    /** Checks that null payloads are rejected. */
    @Test
    void rejectsNullPurchase() {
        assertFalse(InputValidator.isValidPurchaseRequest(null),
                "A null request must be rejected");
    }

    /** Checks that payloads with blank names are rejected. */
    @Test
    void rejectsBlankNamePurchase() {
        PurchaseRequest request = validRequest();
        request.setName("   ");
        assertFalse(InputValidator.isValidPurchaseRequest(request),
                "A request with a blank name must be rejected");
    }

    private PurchaseRequest validRequest() {
        final PurchaseRequest request = new PurchaseRequest();
        request.setBudgetId("budget-1");
        request.setName("Lunch");
        request.setAmount(new BigDecimal("12.50"));
        return request;
    }
}
