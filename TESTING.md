# Testing and Equivalence Partition Map

This document maps the JUnit test cases and Postman requests to the inputs,
equivalence partitions, boundaries, and expected outcomes they cover.

## Partition coverage conventions

- **Valid**: input that belongs to the accepted partition.
- **Invalid**: input that is syntactically or semantically rejected.
- **Boundary**: the smallest accepted value or a value adjacent to a validation
  boundary.
- **Lookup**: data that exists, does not exist, or belongs to another client.
- **No-op/unchanged**: requests or state transitions that must not modify data.

## Service unit and service-integration tests

### `InputValidatorUnitTests`

`src/test/java/com/collective404/budget/validation/InputValidatorUnitTests.java`

| Test method                              | Input/partition                                                                                                  | Boundary/example                                                        | Expected outcome                                     |
|------------------------------------------|------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------|------------------------------------------------------|
| `uuidCheckRejectsBadInput`               | String (Client, Budget, Category, or Purchase ID): NULL, blank, or incorrectly formatted ID string               | `  `, `1-1-1-1-1`                                                       | Rejected                                             |
| `uuidCheckRejectsBadInput`               | String (Client, Budget, Category, or Purchase ID): string in UUID format                                         | `11111111-1111-1111-1111-111111111111`                                  | Accepted                                             |
| `isValidLimitCorrectness`                | String (Category limit): String representing a number with more than 2 decimal places or greater than equal to 0 | `10.250`, `-10`, `0`, `-0.001`                                          | Rejected                                             |
| `isValidLimitCorrectness`                | String (Category limit): String that is not purely a numerical value                                             | `1,000`, `twenty`                                                       | Rejected                                             |
| `isValidLimitCorrectness`                | String (Category limit): String representing a numerical value with up to 2 decimal places greater than 0        | `100`, `1.25`, `.25`, `0.01`                                                    | Accepted                                             |
| `isValidAmountCorrectness`               | BigDecimal (Purchase amount): BigDecimal with a scale greater than 2 or a value less than or equal to 0          | `BigDecimal.valueOf(1, 3)`, `10.125`, `BigDecimal.ZERO`, `0.003`, `-10` | Rejected                                             |                                             |
| `isValidAmountCorrectness`               | BigDecimal (Purchase amount): BigDecimal with a scale less than or equal to 2 and a value greater than 0         | `100`, `1.25`, `.25`                                                    | Rejected                                             |                                             |
| `rejectsZeroPurchaseAmount`              | Purchase amount: invalid zero partition                                                                          | `0.00`                                                                  | Rejected                                             |
| `rejectsPurchaseAmountWithThreeDecimals` | Purchase amount: invalid precision partition                                                                     | `1.001`                                                                 | Rejected because it has more than two decimal places |
| `rejectsMissingRequiredFields`           | Required budget ID: invalid blank partition                                                                      | `" "`                                                                   | Rejected                                             |
| `acceptsValidPurchase`                   | Complete valid purchase                                                                                          | Budget ID `budget-1`, name `Lunch`, amount `12.50`                      | Accepted                                             |

### `CategoryServiceTest`

`src/test/java/com/collective404/budget/service/CategoryServiceTest.java`

| Test method | Input/partition | Boundary/example | Expected outcome |
|---|---|---|---|
| `createsAndPersistsCategoryWithValidLimit` | Valid name and positive limit | Name `Groceries`, limit `23.45` | Category is created and persisted |
| `rejectsCaseInsensitiveDuplicateButAllowsSameNameInAnotherBudget` | Duplicate name within a budget vs same name in another budget | `Groceries`/`gROCERIES` | 409 in the same budget; creation succeeds in a different budget |
| `createsBudgetWhenBudgetIdIsOmitted` | Omitted budget ID with valid budget name | Budget `Home`, category `Utilities`, limit `75.00` | New budget and category are created |
| `rejectsUnknownClientBudgetAndInvalidValues` | Unknown API key, unknown budget, missing API key, invalid name, zero/negative limit, missing budget name | Listed invalid partitions | Correct 401, 404, or 400 response; no category persisted for missing budget name |
| `rejectsBudgetOwnedByAnotherClientWithoutCreatingCategory` | Budget ownership lookup | Budget owned by `another-client` | 403 and no category write |
| `concurrentRequestsForSameCategoryCreateOnlyOne` | Concurrent duplicate writes | Same category name with case differences | One success and one conflict |

### `CategoryUpdateServiceTest`

`src/test/java/com/collective404/budget/service/CategoryUpdateServiceTest.java`

| Test method                     | Input/partition                              | Boundary/example                          | Expected outcome                              |
|---------------------------------|----------------------------------------------|-------------------------------------------|-----------------------------------------------|
| `updatesExistingCategory`       | Valid name and limit                         | `Food`, `150.00`                          | Both fields update and persistence succeeds   |
| `updatesNameOnly`               | Omitted limit                                | Name `Food`, limit omitted                | Name updates; existing `200.00` limit remains |
| `updatesLimitOnly`              | Omitted name                                 | Limit `150.00`, name omitted              | Limit updates; existing name remains          |
| `updatesToLimitEqualsSpent`     | Limit equal to amount spent                  | Limit `50.00`                             | Limit updates                                 |
| `updatesToLimitBelowSpent`      | Limit below amount spent                     | Limit `20.00`                             | Limit updates                                 |
| `rejectsNoUpdateFields`         | Both update fields omitted                   | Name and limit both `null`                | 400                                           |
| `rejectsInvalidName`            | Invalid category-name partition              | `"123!@#"`                                | 400                                           |
| `rejectsInvalidLimit`           | Negative limit partition                     | `-50.00`                                  | 400                                           |
| `rejectsZeroLimit`              | Zero limit partition                         | `0`                                       | 400                                           |
| `rejectsTooLongLimit`           | More than 2 decimal places limit partition   | `200.555`                                 | 400                                           |
| `rejectsUnknownCategory`        | Unknown category lookup                      | `missing-category`                        | 404                                           |
| `rejectsDuplicateName`          | Duplicate name ignoring letter case          | `Groceries` vs `rEnT` where `Rent` exists | 409                                           |
| `failedUpdateDoesNotModifyData` | Invalid update followed by persistence check | Invalid name plus valid limit             | Stored JSON remains unchanged                 |
| `rejectsUpdateForWrongClient`   | Budget ownership mismatch                    | `other-key` accessing `client-1` budget   | 403                                           |

### `PurchaseServiceTest`

`src/test/java/com/collective404/budget/service/PurchaseServiceTest.java`

| Test method                                       | Input/partition                            | Boundary/example                     | Expected outcome                  |
|---------------------------------------------------|--------------------------------------------|--------------------------------------|-----------------------------------|
| `deleteReturnsRecalculatedSpent`                  | Existing purchase with remaining purchases | Delete `20.00`, leave `30.00`        | Spent becomes `30.00`             |
| `deleteReturnsRecalculatedRemaining`              | Recalculated limit minus spent             | Limit `100.00`, spent `30.00`        | Remaining is `70.00`              |
| `deleteReturnsDeletedPurchaseId`                  | Existing purchase                          | Deleted ID `dddd...dddd`             | Deleted purchase ID is returned   |
| `deletePersistsRemovalOfThePurchase`              | Existing purchase removal                  | Purchase is present before deletion  | Purchase is absent afterward      |
| `deleteWithUnknownApiKeyThrowsBadRequest`         | Unknown API key                            | Key not in clients data              | 400                               |
| `deleteWithMissingApiKeyThrowsBadRequest`         | Missing API key                            | `null` key                           | 400                               |
| `deleteBudgetOwnedByAnotherClientThrowsForbidden` | Budget ownership mismatch                  | Other client's budget                | 403                               |
| `deleteUnknownBudgetThrowsNotFound`               | Unknown budget lookup                      | Budget not found                     | 404                               |
| `deleteUnknownPurchaseThrowsNotFound`             | Unknown purchase lookup                    | Missing purchase ID                  | 404                               |
| `deletePurchaseInDifferentBudgetThrowsNotFound`   | Purchase exists only in a different budget | Purchase/budget combination mismatch | 404                               |
| `rejectsOtherClientsBudget`                       | Other client's budget                      | Owner mismatch                       | Rejected                          |
| `createWithUnknownApiKeyThrowsBadRequest`         | Purchase creation with unknown API key     | Unknown key                          | 400                               |
| `rejectsOtherClientsBudgetWithForbiddenStatus`    | Purchase creation/other-budget ownership   | Other client's budget                | 403                               |
| `ownerPurchaseHasExpectedCategory`                | Valid purchase and category lookup         | Owner category `Food`                | Purchase is created in `Food`     |
| `ownerPurchaseHasExpectedAmount`                  | Valid positive purchase amount             | `12.50`                              | Returned purchase retains `12.50` |

### `BudgetServiceTest`

`src/test/java/com/collective404/budget/service/BudgetServiceTest.java`

| Test method                                              | Input/partition                           | Boundary/example                          | Expected outcome                                         |
|----------------------------------------------------------|-------------------------------------------|-------------------------------------------|----------------------------------------------------------|
| `unknownApiKeyIsUnauthorized`                            | Unknown API key lookup                    | `unknown-key`                             | 401                                                      |
| `emptyClientsFileIsUnauthorized`                         | Empty/null client datastore               | `null` clients                            | 401                                                      |
| `unknownBudgetIsNotFound`                                | Budget lookup misses                      | Budget list has only another ID           | 404                                                      |
| `emptyBudgetsFileIsNotFound`                             | Empty/null budget datastore               | `null` budgets                            | 404                                                      |
| `otherClientsBudgetIsForbidden`                          | Valid API key for a different client      | `OTHER_API_KEY`                           | 403                                                      |
| `budgetWithNoOwnerIsForbidden`                           | Budget owner is missing                   | `null` owner                              | 403                                                      |
| `forbiddenRequestNeverReadsPurchases`                    | Forbidden report request                  | Other-client ownership                    | Purchase data is not read                                |
| `ownerGetsReport`                                        | Valid owner with no categories/purchases  | Empty data lists                          | 200                                                      |
| `ownerMatchIgnoresCase`                                  | Owner-name casing differs                 | Uppercase owner name                      | 200                                                      |
| `sameNameClientsCanOnlyReadBudgetsOwnedByTheirId`        | Duplicate client names with different IDs | Two clients share a name                  | ID-matching client gets 200; other gets 403              |
| `budgetWithNoCategoriesHasZeroTotals`                    | No categories/purchases                   | Empty lists                               | Zero totals and no category/purchase rows                |
| `categoryWithNoPurchasesShowsItsFullLimitRemaining`      | Category with no purchases                | Limit `200.00`, spent `0.00`              | Remaining `200.00`, 0 percent                            |
| `computesCategoryAndOverallNumbers`                      | Multiple categories and purchases         | Food `75.50`, Rent `1000.00`              | Category and overall totals match                        |
| `overspentCategoryHasNegativeRemaining`                  | Spent greater than limit                  | Limit `100.00`, spent `150.00`            | Remaining `-50.00`, 150 percent                          |
| `roundsPurchasesUpAndRemainingDown`                      | Monetary rounding partitions              | Purchase `3.331`, limit `10.00`           | Spent `3.34`, remaining `6.66`                           |
| `ignoresOtherBudgetsAndOrphanPurchases`                  | Cross-budget and orphan records           | Records outside requested budget/category | They are excluded                                        |
| `purchaseShowsItsCategoryName`                           | Purchase-category lookup                  | Food category                             | Purchase summary uses `Food`                             |
| `purchasesAreSortedOldestFirst`                          | Purchase date ordering                    | 2026-10-20 vs 2026-10-01                  | Older purchase appears first                             |
| `nullCategoryAndPurchaseListsAreTreatedAsEmpty`          | Null collection partition                 | `null` categories and purchases           | Lists become empty                                       |
| `readFailureIsPassedUp`                                  | Datastore read failure                    | IOException from client read              | IOException reaches the caller/controller                |
| `roundingHelpersTreatNullAsZeroAndZeroLimitHasNoPercent` | Null monetary input and zero limit        | `null`, `0.00`                            | Null rounds to zero; zero limit has no percent           |
| `rejectsCategoryWhenBudgetBelongsToAnotherClient`        | Category creation ownership mismatch      | Owner is `other-client`                   | 403                                                      |
| `rejectedCategoryIsNeverSaved`                           | Rejected category write                   | Ownership mismatch                        | No category write                                        |
| `createsCategoryWhenBudgetBelongsToClient`               | Valid category ownership                  | Budget owner matches client               | Category creation result succeeds                        |
| `createdCategoryIsSaved`                                 | Valid category persistence                | Valid owner and category                  | Category is written                                      |
| `newlyCreatedBudgetStoresClientId`                       | Omitted budget ID                         | New budget creation                       | Budget stores the client's ID/name ownership information |

## HTTP-controller tests

### `BudgetControllerTest`

`src/test/java/com/collective404/budget/controller/BudgetControllerTest.java`

| Test method | Input/partition | Expected outcome |
|---|---|---|
| `returns200WithReport` | Valid UUID and valid API key | 200 with the same report object |
| `trimsApiKeyBeforeLookup` | Valid key surrounded by spaces | Key is trimmed and returns 200 |
| `returns400ForNonUuidId` | Malformed budget ID | 400 |
| `badIdNeverReachesService` | Malformed budget ID | Service is not called |
| `returns401WhenApiKeyMissing` | Missing API key | 401 and status in body |
| `returns401WhenApiKeyBlank` | Blank API key containing spaces | 401 |
| `missingKeyNeverReachesService` | Missing API key | Service is not called |
| `passesServiceRefusalThrough` | Service forbidden result | 403 and service reason |
| `returns404WhenBudgetMissing` | Valid ID but no budget | 404 |
| `returns500WhenDataUnavailable` | Datastore IOException | 500 |
| `returnsForbiddenWhenBudgetDoesNotBelongToClient` | Budget ownership mismatch | 403 |

### `CategoryControllerTest`

`src/test/java/com/collective404/budget/controller/CategoryControllerTest.java`

| Test method | Input/partition | Expected outcome |
|---|---|---|
| `createCategoryReturnsCreatedCategoryWithInitialAmounts` | Valid API key, budget, name, and limit | 201 with initial spent `0.00` |
| `createCategoryCreatesNamedBudgetWhenBudgetIdIsOmitted` | Omitted budget ID plus valid budget name | 201 and generated budget ID |
| `createCategoryRequiresBudgetNameWhenBudgetIdIsOmitted` | Omitted budget ID and omitted budget name | 400 |
| `createCategoryReturnsBadRequestForInvalidInput` | Invalid category name | 400 |
| `createCategoryReturnsNotFoundForUnknownBudget` | Unknown budget ID | 404 |
| `createCategoryReturnsForbiddenForBudgetOwnedByAnotherClient` | Budget owned by another client | 403 |
| `createCategoryReturnsConflictIncludingExistingCategoryId` | Same category repeated in same budget | First 201, second 409 |
| `createCategoryReturnsBadRequestForMalformedJson` | Malformed JSON | 400 |
| `createCategoryReturnsUnauthorizedForUnknownApiKey` | Unknown API key | 401 |
| `createCategoryReturnsUnauthorizedWhenApiKeyIsMissing` | Missing API key | 401 |

### `CategoryUpdateControllerTest`

`src/test/java/com/collective404/budget/controller/CategoryUpdateControllerTest.java`

| Test method | Input/partition | Expected outcome |
|---|---|---|
| `updateCategoryReturnsOk` | Valid name and limit update | 200 and updated fields |
| `updateCategoryNameOnly` | Name present, limit omitted | 200; existing limit remains |
| `updateCategoryLimitOnly` | Limit present, name omitted | 200; existing name remains |
| `updateCategoryReturnsBadRequest` | Neither name nor limit supplied | 400 |
| `updateCategoryReturnsNotFound` | Unknown category ID | 404 |
| `updateCategoryReturnsConflict` | Duplicate name ignoring case | 409 |
| `updateCategoryReturnsBadRequestForMalformedJson` | Malformed JSON | 400 |
| `updateCategoryReturns500WhenDataUnavailable` | Missing purchase datastore file | 500 |
| `updateCategoryRejectsWrongClient` | Valid category, wrong-client API key | 403 |

### `PurchaseControllerTest`

`src/test/java/com/collective404/budget/controller/PurchaseControllerTest.java`

| Test method | Input/partition | Expected outcome |
|---|---|---|
| `addPurchaseUsesApiKeyHeader` | Valid POST, API key, and request body | 201 |
| `addPurchaseWithoutApiKeyReturnsBadRequest` | POST without `X-API-Key` | 400 |
| `deleteExistingPurchaseReturnsOk` | Existing purchase ID and valid budget/key | 200 |
| `deleteResponseContainsRecalculatedTotals` | Successful deletion | Response contains recalculated totals |
| `deleteMissingPurchasePropagatesNotFoundException` | Missing purchase | 404 |
| `deletingFromAnotherClientsBudgetReturnsForbidden` | Budget belongs to another client | 403 |
| `deleteWithInvalidPurchaseIdReturnsBadRequest` | Purchase ID is not a UUID | 400 |
| `deleteWithInvalidApiKeyReturnsBadRequest` | Unknown API key | 400 |
| `deleteWithoutApiKeyReturnsBadRequest` | DELETE without `X-API-Key` | 400 |

## Companion-client tests

### `AuthServiceTest`

| Test method | Partition/example | Expected outcome |
|---|---|---|
| `signupStoresPasswordHashAndReturnsSessionToken` | New valid username/password | Password is stored hashed and a session token is returned |
| `loginComparesPasswordAgainstStoredHash` | Correct credentials vs stored PBKDF2 hash | Login succeeds |

### `ApiExceptionHandlerTest`

| Test method | Partition/example | Expected outcome |
|---|---|---|
| `unauthorizedServiceResponseExplainsHowToFixCredentials` | 401 response from downstream service | Human-readable credential guidance is returned |

### `BudgetApiClientTest`

| Test method | Partition/example | Expected outcome |
|---|---|---|
| `updateCategoryUsesApiKeyAndNoClientId` | Category PATCH request | `X-API-Key` is sent and client ID is not |
| `createPurchaseUsesApiKeyAndNoClientId` | Purchase POST request | `X-API-Key` is sent and client ID is not |
| `deletePurchaseUsesApiKeyAndBudgetId` | Purchase DELETE request | API key header and budget query parameter are sent |

### `BudgetReportComposerTest`

| Test method | Partition/example | Expected outcome |
|---|---|---|
| `dateFilterUsesLocallyEditedPurchaseFieldsAndRebuildsTotals` | Locally edited purchase fields plus date filter | Composer uses local values and recalculates totals |

### `CategorySuggestionServiceTest`

| Test method | Partition/example | Expected outcome |
|---|---|---|
| `suggestsMatchingCategoryFromPurchaseDescription` | Purchase description matches a category keyword | Matching category is suggested |
| `usesMiscCategoryForUnrecognizedPurchase` | Description matches no category | Miscellaneous category is used |

### `ClientApiTest`

| Test method | Partition/example | Expected outcome |
|---|---|---|
| `signedInUsersCanOnlySeeTheirOwnTrackingAccounts` | Accounts owned by the signed-in user vs another user | Only the signed-in user's accounts are returned |
| `demoCredentialsCanLogInAndHaveSeededBudgets` | Public demo credentials and seeded budget mappings | Login succeeds and the expected seeded budgets are available |

### `ClientBrowserSmokeIT`

`client/src/test/java/com/collective404/bankclient/e2e/ClientBrowserSmokeIT.java`

Run this browser test with the `browser-e2e` profile, as described in
`client/PLAYWRIGHT.md`.

| Test method | Partition/example | Expected outcome |
|---|---|---|
| `displaysSignInPage` | Client starts with an isolated in-memory database and browser navigates to its random local port | HTTP 200; Harbor title, sign-in heading, username, and password fields are visible |

This is a browser setup smoke test only. It does not yet test login or
client/service user workflows.

## Endpoint-to-partition mapping

### `POST /budget/category`

| Partition | Test/collection evidence |
|---|---|
| Valid API key, existing owned budget, valid name/limit | `CategoryServiceTest.createsAndPersistsCategoryWithValidLimit`, `CategoryControllerTest.createCategoryReturnsCreatedCategoryWithInitialAmounts`, `post-category.postman_collection.json` — Create category in own budget |
| Missing or unknown API key | `CategoryServiceTest.rejectsUnknownClientBudgetAndInvalidValues`, `CategoryControllerTest.createCategoryReturnsUnauthorizedForUnknownApiKey` and Missing variant, Postman — Invalid API key |
| Omitted budget ID; valid budget name | `CategoryServiceTest.createsBudgetWhenBudgetIdIsOmitted`, `CategoryControllerTest.createCategoryCreatesNamedBudgetWhenBudgetIdIsOmitted` |
| Omitted budget ID; missing budget name | `CategoryServiceTest.rejectsUnknownClientBudgetAndInvalidValues`, `CategoryControllerTest.createCategoryRequiresBudgetNameWhenBudgetIdIsOmitted` |
| Unknown budget ID | `CategoryServiceTest.rejectsUnknownClientBudgetAndInvalidValues`, `CategoryControllerTest.createCategoryReturnsNotFoundForUnknownBudget`, Postman — Unknown budget |
| Other client's budget | `CategoryServiceTest.rejectsBudgetOwnedByAnotherClientWithoutCreatingCategory`, `CategoryControllerTest.createCategoryReturnsForbiddenForBudgetOwnedByAnotherClient`, Postman — Budget owned by another client |
| Invalid name | `CategoryServiceTest.rejectsUnknownClientBudgetAndInvalidValues`, `CategoryControllerTest.createCategoryReturnsBadRequestForInvalidInput` |
| Zero or negative limit | `CategoryServiceTest.rejectsUnknownClientBudgetAndInvalidValues` |
| More than two decimal places | Postman — Limit with more than two decimal places |
| Case-insensitive duplicate name | `CategoryServiceTest.rejectsCaseInsensitiveDuplicateButAllowsSameNameInAnotherBudget`, `CategoryControllerTest.createCategoryReturnsConflictIncludingExistingCategoryId` |
| Concurrent duplicate creation | `CategoryServiceTest.concurrentRequestsForSameCategoryCreateOnlyOne` |

### `PATCH /budget/category`

| Partition | Test/collection evidence |
|---|---|
| Both name and limit valid | `CategoryUpdateServiceTest.updatesExistingCategory`, `CategoryUpdateControllerTest.updateCategoryReturnsOk`, Postman — Update category successfully |
| Name only | `CategoryUpdateServiceTest.updatesNameOnly`, `CategoryUpdateControllerTest.updateCategoryNameOnly` |
| Limit only | `CategoryUpdateServiceTest.updatesLimitOnly`, `CategoryUpdateControllerTest.updateCategoryLimitOnly` |
| Neither field supplied | `CategoryUpdateServiceTest.rejectsNoUpdateFields`, `CategoryUpdateControllerTest.updateCategoryReturnsBadRequest` |
| Invalid name | `CategoryUpdateServiceTest.rejectsInvalidName`, `CategoryUpdateControllerTest.updateCategoryReturnsConflict` uses a duplicate instead of an invalid name; Postman — Invalid category name |
| Negative limit | `CategoryUpdateServiceTest.rejectsInvalidLimit` |
| Unknown budget | `CategoryUpdateControllerTest.updateCategoryReturnsNotFound` currently maps this partition to an unknown category, while Postman — Nonexistent budget covers the budget lookup |
| Unknown category | `CategoryUpdateServiceTest.rejectsUnknownCategory`, `CategoryUpdateControllerTest.updateCategoryReturnsNotFound`, Postman — Nonexistent category |
| Duplicate name ignoring case | `CategoryUpdateServiceTest.rejectsDuplicateName`, `CategoryUpdateControllerTest.updateCategoryReturnsConflict` |
| Wrong-client API key | `CategoryUpdateServiceTest.rejectsUpdateForWrongClient`, `CategoryUpdateControllerTest.updateCategoryRejectsWrongClient` |
| Missing/invalid API key | `CategoryUpdateControllerTest.updateCategoryRejectsWrongClient` covers wrong-client authorization, while Postman — Nonexistent API key covers invalid-key rejection |
| Malformed JSON | `CategoryUpdateControllerTest.updateCategoryReturnsBadRequestForMalformedJson` |
| Datastore unavailable | `CategoryUpdateControllerTest.updateCategoryReturns500WhenDataUnavailable` |

### `GET /budget/{budgetId}`

| Partition | Test/collection evidence |
|---|---|
| Valid owned budget and valid key | `BudgetServiceTest.ownerGetsReport`, `BudgetControllerTest.returns200WithReport`, Postman — Get own budget report |
| Malformed budget ID | `BudgetControllerTest.returns400ForNonUuidId`, `badIdNeverReachesService`, Postman — Malformed budget ID |
| Missing API key | `BudgetControllerTest.returns401WhenApiKeyMissing`, blank-key test, Postman — Missing API key |
| Unknown API key | `BudgetServiceTest.unknownApiKeyIsUnauthorized`, Postman — Unknown API key |
| Empty client or budget data | `BudgetServiceTest.emptyClientsFileIsUnauthorized`, `emptyBudgetsFileIsNotFound` |
| Unknown budget | `BudgetServiceTest.unknownBudgetIsNotFound`, `BudgetControllerTest.returns404WhenBudgetMissing`, Postman — Unknown budget |
| Another client's budget | `BudgetServiceTest.otherClientsBudgetIsForbidden`, `BudgetControllerTest.returnsForbiddenWhenBudgetDoesNotBelongToClient`, Postman — Another client's budget |
| No categories or purchases | `BudgetServiceTest.budgetWithNoCategoriesHasZeroTotals`, `categoryWithNoPurchasesShowsItsFullLimitRemaining` |
| Category/purchase totals | `BudgetServiceTest.computesCategoryAndOverallNumbers`, overspend, rounding, sorting, and orphan tests |
| Datastore unavailable | `BudgetServiceTest.readFailureIsPassedUp`, `BudgetControllerTest.returns500WhenDataUnavailable` |

### `POST /purchases`

| Partition | Test/collection evidence |
|---|---|
| Valid API key, owned budget, valid purchase | `PurchaseServiceTest.ownerPurchaseHasExpectedCategory` and `ownerPurchaseHasExpectedAmount`, `PurchaseControllerTest.addPurchaseUsesApiKeyHeader`, Postman — Create purchase |
| Missing API key | `PurchaseControllerTest.addPurchaseWithoutApiKeyReturnsBadRequest` |
| Invalid/unknown API key | `PurchaseServiceTest.createWithUnknownApiKeyThrowsBadRequest`, `PurchaseControllerTest.addPurchaseWithoutApiKeyReturnsBadRequest` and `deleteWithInvalidApiKeyReturnsBadRequest`, Postman — Invalid API key |
| Unknown budget | Postman — Unknown budget |
| Another client's budget | `PurchaseServiceTest.rejectsOtherClientsBudgetWithForbiddenStatus`, Postman — Another client's budget |
| Zero purchase amount | `InputValidatorUnitTests.rejectsZeroPurchaseAmount`, Postman — Zero purchase amount |
| Negative or more than two decimal places | `InputValidatorUnitTests` precision test; negative amount is an identified boundary requiring an explicit test |

### `DELETE /purchases/{id}`

| Partition | Test/collection evidence |
|---|---|
| Existing purchase with valid key/budget | `PurchaseServiceTest.deleteReturnsRecalculatedSpent`, remaining/ID/persistence tests, `PurchaseControllerTest.deleteExistingPurchaseReturnsOk`, Postman — Delete purchase |
| Repeated deletion of the same purchase | Postman — Delete same purchase again |
| Missing API key | `PurchaseServiceTest.deleteWithMissingApiKeyThrowsBadRequest`, `PurchaseControllerTest.deleteWithoutApiKeyReturnsBadRequest` |
| Invalid/unknown API key | `PurchaseServiceTest.deleteWithUnknownApiKeyThrowsBadRequest`, `PurchaseControllerTest.deleteWithInvalidApiKeyReturnsBadRequest`, Postman invalid-key use |
| Unknown budget | `PurchaseServiceTest.deleteUnknownBudgetThrowsNotFound` |
| Unknown purchase | `PurchaseServiceTest.deleteUnknownPurchaseThrowsNotFound`, `PurchaseControllerTest.deleteMissingPurchasePropagatesNotFoundException` |
| Purchase in a different budget | `PurchaseServiceTest.deletePurchaseInDifferentBudgetThrowsNotFound` |
| Another client's budget | `PurchaseServiceTest.deleteBudgetOwnedByAnotherClientThrowsForbidden`, `PurchaseControllerTest.deletingFromAnotherClientsBudgetReturnsForbidden`, Postman — Budget owned by another client |
| Malformed purchase ID | `PurchaseControllerTest.deleteWithInvalidPurchaseIdReturnsBadRequest`, Postman — Malformed purchase ID |

## Coverage and known gaps

The checked-in JaCoCo report currently shows approximately 76.12% branch
coverage, below the rubric's 80% target. This partition map is intended to
support adding the missing boundary cases rather than treating named test
methods as sufficient evidence alone.

Priority gaps include:

1. Explicit tests for zero and negative category limits, and limit precision. - done
2. Explicit tests for limit equal to, below, and above spent amount. - done
3. Negative purchase amounts, exactly-two-decimal boundaries, and malformed
   purchase JSON.
4. Missing/unknown budget and category partitions for PATCH where the suite
   currently relies on one or more of unit, controller, and Postman coverage.
5. Datastore failure and malformed-ID partitions for every endpoint where
   applicable.



## Browser End-to-End Workflow Tests

### `ClientBrowserWorkflowIT`

`client/src/test/java/com/collective404/bankclient/e2e/ClientBrowserWorkflowIT.java`

These tests use Playwright for Java to verify browser-based client workflows and interactions with the Budget Service.

| Test method | Input/partition | Expected outcome |
|---|---|---|
| `demoUserCanViewSeededBudgets` | Valid demo credentials | User signs in and seeded budgets are displayed |
| `registersSignsOutAndSignsBackIn` | Valid new user credentials | Registration, logout, and subsequent login succeed |
| `createsAccountAndDisplaysItInAccountList` | Valid account information | New account appears in the account list |
| `createsAccountLinkedBudgetAndCategory` | Valid linked budget and category | Budget and category are created and displayed |
| `addsPurchaseAndChecksSuggestedCategoryAndTotals` | Valid purchase amount and description | Suggested category and updated totals are displayed |
| `createsPersonalBudgetAndUpdatesReport` | Valid personal budget and purchase | Report reflects the purchase and remaining balance |
| `editsPersonalPurchaseAndChecksLinkedRestrictions` | Editable personal purchase and restricted linked purchase | Personal purchase is updated and linked purchase fields remain restricted |
| `filtersAndDeletesPurchaseAndChecksTotals` | Date, account, and budget filters; valid purchase deletion | Filtered results, purchase deletion, and updated totals are verified |

### Coverage Limitation

Category-based purchase filtering is not covered because the current browser client does not expose a category filter. Date, account, and budget filtering are covered.

### Execution Results

- Date: December 6, 2026
- Tests run: 9 (1 existing smoke test and 8 workflow tests)
- Failures: 0
- Errors: 0
- Skipped: 0
- Build status: SUCCESS
