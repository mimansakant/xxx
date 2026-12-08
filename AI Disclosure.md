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

- Creating the client, alongside debugging it (token counts listed per prompt)
```
Create a client for our service in a seperate folder with the given specifications (do not use readme to understand service, as it is stale): **Bank application: An application for a bank could provide budgeting functionality to its users with accounts at that bank. It could integrate the actual account information, including purchases made through that bank, to automatically update the budget, while also allowing the user to set their own budgets and input their own additional purchases from different sites.

Each bank client instance needs to have their own api key token.

Each instance should offer the following functionality

- Users can login and/or sign up for accounts using username and password
- Users can create bank accounts (credit, debit, whatever else have you)
- Users can create budgets and connect them to a specific bank account
- Users can make purchases from their bank accounts, and when this is done these purchases are reflected in their budget. These are automatically assigned a category based on details from the purchase
- Users can also make purchases not from a bank account, in which case they can merely supply the purchase information and the budget it should be counted towards without connecting it to a specific bank account. In this case it could be for a budget connected to the user alone rather than a specific bank account for said user.
- Users can update the category of any purchase from an account or that they supplied to the application. Other details can be updated for purchases supplied by the user, but not for purchases made from an account
- Users can view their purchase history in total or for each account as well as their budgets with amount used and amount remaining and breakdowns by account or category
- Users can filter any view by date
any capabilities not in the service needs to be implemented in the client. the service should merely act as an api
(98k tokens)
```

```
now add some pre- seeding. For the service this means:

Creating 2-3 more clients. At least 2 should have the same bank name, the other should be a different bank name. All need different id's and apiKey's
Add some budgets associated with these new clients to budgets.json. Lets give each client at least 10 budgets. Note budgets can have the same names BUT must have different ids
Add some categories per budget. Give each budget a random num of categories from 0-5
Add some purchases to each budget/category. Again a random number from 0-5
For the client, pre seeding would entail creating some user and password combinations & connecting them either to pre-seeded budgets as listed above OR to no budgets. Create at least 3 users. Note in readme or some other form of documentation each username and password combination, so that the TA can use them to login as a user on the client without creating a new user at first
(32k tokens)
```

```
now create a .md file in the base project folder with directions on how to run the client and server, so that our TA can run it. Make sure it states that the resources files have been prepopulated, and what they have been populated with
(5k tokens)
```

```
some issues with the client i am seeing rn as i try running it: i am able to login as harbor.alex, however when i try to view budgets i get 'Budget service request failed (HTTP 401)'. When i try to create a new banking account i get 'Cannot read properties of null (reading 'reset')'
(15k tokens)
```

```
okay, now i see new bank account creation and such. was also able to update limit of purchase. but when i try to update limit of category i get this response: {"status":502,"reason":"Budget service could not be reached"}. DO NOT EDIT CODE YET, help me figure out if this is a service issue (service logic is wrong somewhere) or a client side code issue. Because I am able to create new budgets, add new purchases, and delete purchases, and the budget info updates accordingly. Just cannot seem to change th elimit of a pre existing category
(19k tokens)
```

- Fixing errors in tests caused by implementation changes using the following prompts.

```
Explain why this job failed. Why is report() returning null?
(141k tokens)
```
```
Explain why this job failed. How to handle thrown errors?
(69k tokens)
```
```
Explain why this job failed.
(5k tokens)
```

- Fixing purchase creation persistence error (3k tokens)

```
change createPurchase() to call savePurchase() so that purchase creation DOES persist
```

- Debugging unexpected test results and inability to run tests locally (Free Claude, no tokens reported)
```
What exception to catch for JSON parse error: Unexpected end-of-input: expected close marker for Object?
```
```
java.lang.IllegalStateException: Could not initialize plugin: interface org.mockito.plugins.MockMaker (alternate: null)
```
```
java.lang.IllegalStateException: Could not initialize plugin: interface org.mockito.plugins.MockMaker (alternate: null)

	at org.mockito.internal.configuration.plugins.PluginLoader$1.invoke(PluginLoader.java:85)
	at jdk.proxy1/jdk.proxy1.$Proxy14.isTypeMockable(Unknown Source)
	at org.mockito.internal.util.MockUtil.typeMockabilityOf(MockUtil.java:78)
	at org.mockito.internal.util.MockCreationValidator.validateType(MockCreationValidator.java:22)
	at org.mockito.internal.creation.MockSettingsImpl.validatedSettings(MockSettingsImpl.java:275)
	at org.mockito.internal.creation.MockSettingsImpl.build(MockSettingsImpl.java:236)
	at org.mockito.internal.MockitoCore.mock(MockitoCore.java:82)
	at org.mockito.Mockito.mock(Mockito.java:2185)
	at org.mockito.internal.configuration.MockAnnotationProcessor.processAnnotationForMock(MockAnnotationProcessor.java:79)
	at org.mockito.internal.configuration.MockAnnotationProcessor.process(MockAnnotationProcessor.java:28)
	at org.mockito.internal.configuration.MockAnnotationProcessor.process(MockAnnotationProcessor.java:25)
	at org.mockito.internal.configuration.IndependentAnnotationEngine.createMockFor(IndependentAnnotationEngine.java:44)
	at org.mockito.internal.configuration.IndependentAnnotationEngine.process(IndependentAnnotationEngine.java:72)
	at org.mockito.internal.configuration.InjectingAnnotationEngine.processIndependentAnnotations(InjectingAnnotationEngine.java:62)
	at org.mockito.internal.configuration.InjectingAnnotationEngine.process(InjectingAnnotationEngine.java:47)
	at org.mockito.MockitoAnnotations.openMocks(MockitoAnnotations.java:81)
	at org.mockito.internal.framework.DefaultMockitoSession.<init>(DefaultMockitoSession.java:43)
	at org.mockito.internal.session.DefaultMockitoSessionBuilder.startMocking(DefaultMockitoSessionBuilder.java:83)
	at org.mockito.junit.jupiter.MockitoExtension.beforeEach(MockitoExtension.java:160)
	at java.base/java.util.ArrayList.forEach(ArrayList.java:1612)
	at java.base/java.util.ArrayList.forEach(ArrayList.java:1612)
	Suppressed: java.lang.NullPointerException: Cannot invoke "java.util.Set.forEach(java.util.function.Consumer)" because the return value of "org.junit.jupiter.api.extension.ExtensionContext$Store.remove(Object, java.lang.Class)" is null
		at org.mockito.junit.jupiter.MockitoExtension.afterEach(MockitoExtension.java:194)
		... 2 more
Caused by: java.lang.IllegalStateException: Internal problem occurred, please report it. Mockito is unable to load the default implementation of class that is a part of Mockito distribution. Failed to load interface org.mockito.plugins.MockMaker
	at org.mockito.internal.configuration.plugins.DefaultMockitoPlugins.create(DefaultMockitoPlugins.java:105)
	at org.mockito.internal.configuration.plugins.DefaultMockitoPlugins.getDefaultPlugin(DefaultMockitoPlugins.java:79)
	at org.mockito.internal.configuration.plugins.PluginLoader.loadPlugin(PluginLoader.java:75)
	at org.mockito.internal.configuration.plugins.PluginLoader.loadPlugin(PluginLoader.java:49)
	at org.mockito.internal.configuration.plugins.PluginRegistry.<init>(PluginRegistry.java:29)
	at org.mockito.internal.configuration.plugins.Plugins.<clinit>(Plugins.java:26)
	at org.mockito.internal.MockitoCore.<clinit>(MockitoCore.java:71)
	at org.mockito.Mockito.<clinit>(Mockito.java:1764)
	at org.mockito.junit.jupiter.MockitoExtension.beforeEach(MockitoExtension.java:156)
	... 2 more
Caused by: java.lang.reflect.InvocationTargetException
	at java.base/java.lang.reflect.Constructor.newInstanceWithCaller(Constructor.java:502)
	at java.base/java.lang.reflect.Constructor.newInstance(Constructor.java:486)
	at org.mockito.internal.configuration.plugins.DefaultMockitoPlugins.create(DefaultMockitoPlugins.java:103)
	... 10 more
Caused by: org.mockito.exceptions.base.MockitoInitializationException: 
Could not initialize inline Byte Buddy mock maker.

It appears as if your JDK does not supply a working agent attachment mechanism.
Java               : 27
JVM vendor name    : Oracle Corporation
JVM vendor version : 27+35-2325
JVM name           : OpenJDK 64-Bit Server VM
JVM version        : 27+35-2325
JVM info           : mixed mode, sharing
OS name            : Mac OS X
OS version         : 26.6.2

	at org.mockito.internal.creation.bytebuddy.InlineDelegateByteBuddyMockMaker.<init>(InlineDelegateByteBuddyMockMaker.java:252)
	at org.mockito.internal.creation.bytebuddy.InlineByteBuddyMockMaker.<init>(InlineByteBuddyMockMaker.java:23)
	... 13 more
Caused by: java.lang.IllegalStateException: Failed to resolve the class file version of the current VM: This JVM's version string does not seem to be valid: 27
	at net.bytebuddy.ClassFileVersion$VersionLocator$Unresolved.resolve(ClassFileVersion.java:676)
	at net.bytebuddy.ClassFileVersion.ofThisVm(ClassFileVersion.java:358)
	at org.mockito.internal.PremainAttachAccess.getInstrumentation(PremainAttachAccess.java:42)
	at org.mockito.internal.creation.bytebuddy.InlineDelegateByteBuddyMockMaker.<clinit>(InlineDelegateByteBuddyMockMaker.java:136)
	... 14 more
```

### Tool List
- VSCode Copilot
- GitHub Copilot
- Claude


- Creating browser end-to-end tests using ChatGPT:
  - Generated eight Playwright for Java workflow tests in `ClientBrowserWorkflowIT.java` based on the planned test cases in PR #30.
  - Assisted with environment configuration, test implementation, debugging, and updating `TESTING.md`.
  - All eight workflow tests and the existing smoke test were executed locally using Maven. All nine tests passed with no failures or errors.
  - Category-based filtering remains uncovered because the current browser client does not provide a category filter.
