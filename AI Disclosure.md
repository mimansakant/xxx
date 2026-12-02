## AI Disclosure
AI was used in our project for the following:
- Creating automated test suites: prompts were to create code for specified test case branches
- Create the baseline folder structure with file stubs
- Create the original checkstyle.xml, which was then edited to follow that of the Miniproject
- Create BudgetDataStore. Prompted to create a class for file reads and writes, resulting code edited for errors
- Fixing Checkstyle errors using following prompt (33k tokens):

```
i have a checkstyle report in @checkstyle.html. Please edit @BudgetControllerTest.java, @CategoryControllerTest.java, @CategoryUpdateControllerTest.java, @BudgetReportResponse.java, @CategoryRequest.java, @CategoryResponse.java, @CategoryUpdateRequest.java, @Budget.java, @Category.java, @Purchase.java, @BudgetService.java, @BudgetServiceTest.java, @CategoryServiceTest.java @CategoryUpdateServiceTest.java @BudgetDataStore.java @InputValidator.java, @InputValidatorUnitTests.java SUCH THAT they fix these errors (ONLY fix these errors, do not try to otherwise optomize or edit code)
```

- Adding 1 new functionality to version 2 of POST /budget/category using following prompt (10k tokens):

```
change the necessary code in @BudgetService.java, @BudgetController.java, @CategoryRequest.java and @CategoryResponse.java so that in the path where no budgetId is supplied and hence createCategory needs to create a new budget, the client is required to input a budget name in the request body
**only update the code related to createCategory
```

- Converted clientId usage to x-api-key usage following another route's logic in POST /budget/category using following prompt (20k tokens):

```
edit createCategoryWithLock in @BudgetService.java to support the new addition of apiKey in place of clientId. apiKey is what a unique client holds. The logic for checking it should be similar to that seen in buildReportForClient in the same file
```

- Added postman tests for POST /budget/category route using following prompt (4k tokens):

```
add some postman tests for the post /budget/category endpoint to @post-category.postman_collection.json . I specifically want these cases: (1) valid client api key & valid budget belonging to client & valid category name + limit, (2) invalid client api key, (3) valid api key, invalid budget, (4) valid api and budget ids, but budget does not belong to given client, (5) valid api and budget ids but limit given has more then 2 decimal places. Use the format seen in @get-budget.postman_collection.json as a reference
```

- Changed local.postman_environment.json to hold a template for testing using following prompt (2k tokens)

```
okay. i did some online research and the internet says @local.postman_environment.json should store and run environment-specific variables like local server URLs, API keys, and test credentials. HOWEVER as its not good to commit secrets, I would like you to edit the file to make it a template file. So it holds variables and such that @post-category.postman_collection.json and @get-budget.postman_collection.json need to run. Please edit it for me accordingly!
```
- Changed all endpoints as needed after changing POST /budget/category to store a budget with a client's name instead of a client's X-API-KEY (25k tokens)
```
edit @BudgetService.java, @BudgetController.java with the following knowledge: when a new budget is created it stores the client's name instead of the client's api token. Then when we want to check that the given api token (for request) matches the one owning the budget, we must use the client's name to go into the clients.json datastore to get that client's x api token for comparison. Use @clients.json as a reference to how client information is stored. You may also need to edit test cases so they still run as expected
```
- Mapped out where I would need to change code to use exceptions rather then Maps + Updated test cases so they would use this new return format using following prompts
```
i recently merged a branch that created exceptions. Look at the code base and tell me what files will need to be changed to use these exceptions (and which functions in the files), then tell me what other files would need to be changed in response to the exceptions being used instead. The type of error (like 400, 404, etc) for each path should never change. do NOT edit any code (13k tokens)

Now change test cases that relied on the old return format of createCategory and updatecategory. i updated the to now throw runtime exceptions instead of return maps. WHAT the tests check for logically should not change, merely the manner in which they check it should, as they no longer need to parse maps (24k tokens)
```
- Edited updateCategory code to use apiKey like the createCategory function does (4k tokens)
```
edit the code in the updateCategory function so that it uses an apiKey instead of clientId, similar to how createCategory's logic does so. One such change is changing the input to be apiKey instead of clientId. Another such change is ensure api key is valid before doing any other operations, Any other changes you can make to this file alone to ensure that updateCategory reflects this new functionality, do so
```
- Edited postman tests for post /category and created postman tests for patch /category (6k tokens)
```
now edit the postman tests in post-category.postman_collection.json according to the new return values of the POST category endpoint. ALSO create a postman collection for PATCH category endpoint, with at least 5 test cases, covering at least 1) success, 2) failure due to nonexistent api key, 3) failure due to non existent budget/category, 4) failure due to tryna update with bad value
```
- Added documentation for postman collections (7k tokens)
```
create a new md file called POSTMAN.md that details how to run the postman collection (on linux/macOS and windows cmd line) and what needs to be downloaded as well
```

- Understanding then fixing merge conflicts in delete-purchases-iter2, understanding then fixing Mockito stubbing warnings (34k tokens). User prompts in order shown below

```
dont edit any code but explain to me why when i run mvn clean verify on the current branch i get the errors i receive. Im trying to figure out what should and should not be kept in the merge conflict resolutions and to do so i need this branch to pass mvn clean verify pre merge

...try to resolve these merge conflicts for me but do NOT push or commit, and also do not run the tests/dont focus on if they pass or not

okay now do not write any code but i am getting these 2 errors: PurchaseServiceTest.rejectsOtherClientsBudget » UnnecessaryStubbing
Unnecessary stubbings detected.
Clean & maintainable test code requires zero unnecessary code.
Following stubbings are unnecessary (click to navigate to relevant line of code):
  1. -> at com.collective404.budget.service.PurchaseServiceTest.serviceWithBudgetOwner(PurchaseServiceTest.java:301)
Please remove unnecessary stubbings or use 'lenient' strictness. More info: javadoc for UnnecessaryStubbingException class.
[ERROR]   PurchaseServiceTest.rejectsOtherClientsBudgetWithForbiddenStatus » UnnecessaryStubbing
Unnecessary stubbings detected.
Clean & maintainable test code requires zero unnecessary code.
Following stubbings are unnecessary (click to navigate to relevant line of code):
  1. -> at com.collective404.budget.service.PurchaseServiceTest.serviceWithBudgetOwner(PurchaseServiceTest.java:301)
Please remove unnecessary stubbings or use 'lenient' strictness. More info: javadoc for UnnecessaryStubbingException class.
**explain why these stubbings are unnecessary, as i did not create these test cases and hence dont fully understand why they do the stubbing they do

then what could i do to these tests to stop this strict stubbing warning w/o just deleting the 2 tests?

okay now you are allowed to change code as you mentioned in the first solution

```
- Edited purchase code to use custom exceptions, return records, use apiKey instead of clientId, and increased error throwing logic in deletePurchase. User prompts in order shown below
```
edit the createPurchase code in both PurchaseService.java
 and PurchaseController.java
 so that it throws our team's custom exceptions instead of ResponseStatusException, AND so it returns a record (like createCategory and updateCategory currently do). The code of errors thrown should remain the same (6k tokens)

now edit the deletePurchase code in both locations so that it throws our team's custom exceptions from the service instead of returning null AND so it returns a record on success. The controller should propogate as the budget controller does (9k tokens)

i didnt realize it [the deletePurchase logic] only threw a 404 not found error. Change its code (and add more test cases if need be) so that error codes/messages match the error better (for example, a missing apiKey or malformed one should be bad request. trying to delete a purchase from a plan the client has no access to should give a forbidden error) (16k tokens)

now edit the purchase controller & service code to use apiKey instead of clientId, similar to how the budget code uses it, as that is what we are using going forward (20k tokens)
```

### Tool List
- VSCode Copilot