# Running the Postman collections

These collections exercise the Budget Service running locally at
`http://localhost:8080`. They are in the `postman` directory:

- `post-category.postman_collection.json`
- `patch-category.postman_collection.json`
- `get-budget.postman_collection.json`
- `post-purchases.postman_collection.json`
- `delete-purchases.postman_collection.json`
- `local.postman_environment.json` (the `Local environment template`)

Import and run the endpoint-specific collections you need.

## What to install

To run the service and the collections from the command line, install:

1. **Java JDK 21** — required by this project.
2. **Apache Maven** — used to build and start the service.
3. **Node.js (includes npm)** and **Newman** — Newman is the Postman collection
   runner for the command line. Install Newman after Node.js:

   ```sh
   npm install --global newman
   ```

Alternatively, install **Postman Desktop** to import and run the collections
using its graphical interface; Newman is not needed for that option. Java,
Maven, Node.js, and Postman are separate downloads. Use the official
distributions for your operating system.

## Prepare local data and environment

1. Open a terminal in the repository root (the directory containing `pom.xml`).
   The service reads and writes JSON files under
   `src/main/resources/data`, so start it from this directory.
2. The checked-in data starts with client records, but `budgets.json` and
   `categories.json` are empty. Create an initial budget before running the
   collections:
   - In Postman, import `post-category.postman_collection.json` and the
     `Local` environment.
   - Set the environment's `apiKey` to a client key in
     `src/main/resources/data/clients.json`.
   - Send a `POST /budget/category` request with this body, omitting
     `budgetId`. Use a category name different from `Postman category`:

     ```json
     {
       "budgetName": "Local Postman budget",
       "name": "Bootstrap category",
       "limit": 200.00
     }
     ```

   - Copy the new budget's ID from `src/main/resources/data/budgets.json` into
     the environment's `budgetId`.
3. Set `otherApiKey` and `otherClientBudgetId` to a different client's API key
   and budget ID if you want to pass all of the authorization checks. The
   environment template deliberately contains placeholders; replace them
   before running. Keep real/local values out of committed files.

The POST category collection creates a category named `Postman category` and
stores its ID in `categoryId`. Run it before the PATCH and purchase collections.
If you run the POST category collection again, its fixed category name may
already exist; use a fresh local data set or change the request's category name.

The POST purchases collection creates one purchase and saves its ID as
`purchaseId` in the active environment. Run it before
`delete-purchases.postman_collection.json`; the delete collection first deletes
that purchase, then verifies a repeated deletion returns 404. Use the same
environment for both collections. The primary key must own `budgetId` and
`categoryId`; `otherApiKey` and `otherClientBudgetId` must belong to a different
client.

## Start the service

Run this from the repository root in one terminal and leave it running:

```sh
mvn spring-boot:run
```

By default, the service listens on port `8080`. Open a second terminal in the
repository root to run Newman, or use Postman Desktop.

## Run from Linux or macOS

Check that the required command-line tools are available:

```sh
java -version
mvn -version
node --version
npm --version
newman --version
```

Run the POST category collection first. The example uses the environment
template; replace the placeholder values (or use your own untracked local
environment file). The command exports the `categoryId` set by the successful
POST request:

```sh
newman run postman/post-category.postman_collection.json \
  --environment postman/local.postman_environment.json \
  --env-var "apiKey=YOUR_CLIENT_API_KEY" \
  --env-var "budgetId=YOUR_CLIENT_BUDGET_UUID" \
  --env-var "otherClientBudgetId=OTHER_CLIENT_BUDGET_UUID" \
  --export-environment postman/local-run.postman_environment.json
```

Then run PATCH using the exported environment, followed by GET:

```sh
newman run postman/patch-category.postman_collection.json \
  --environment postman/local-run.postman_environment.json

newman run postman/get-budget.postman_collection.json \
  --environment postman/local-run.postman_environment.json \
  --env-var "otherApiKey=OTHER_CLIENT_API_KEY"
```

To create and then delete a purchase using that same environment:

```sh
newman run postman/post-purchases.postman_collection.json \
  --environment postman/local-run.postman_environment.json \
  --export-environment postman/local-run.postman_environment.json

newman run postman/delete-purchases.postman_collection.json \
  --environment postman/local-run.postman_environment.json
```

The purchase collection expects an existing category; `categoryId` must belong
to `budgetId`. The successful create request saves `purchaseId` for the delete
run.

## Run from Windows Command Prompt

Install the same prerequisites, open **Command Prompt** in the repository
root, and check the tools:

```cmd
java -version
mvn -version
node --version
npm --version
newman --version
```

In the first Command Prompt window, start the service:

```cmd
mvn spring-boot:run
```

Open a second Command Prompt window in the repository root. Run the POST
category collection, replacing the placeholder values. It exports the
generated `categoryId` for later runs:

```cmd
newman run postman\post-category.postman_collection.json --environment postman\local.postman_environment.json --env-var "apiKey=YOUR_CLIENT_API_KEY" --env-var "budgetId=YOUR_CLIENT_BUDGET_UUID" --env-var "otherClientBudgetId=OTHER_CLIENT_BUDGET_UUID" --export-environment postman\local-run.postman_environment.json
```

Then run PATCH and GET:

```cmd
newman run postman\patch-category.postman_collection.json --environment postman\local-run.postman_environment.json

newman run postman\get-budget.postman_collection.json --environment postman\local-run.postman_environment.json --env-var "otherApiKey=OTHER_CLIENT_API_KEY"
```

To create and then delete a purchase using that same environment:

```cmd
newman run postman\post-purchases.postman_collection.json --environment postman\local-run.postman_environment.json --export-environment postman\local-run.postman_environment.json

newman run postman\delete-purchases.postman_collection.json --environment postman\local-run.postman_environment.json
```

## Run with Postman Desktop

1. Import the endpoint-specific collection JSON files and
   `local.postman_environment.json`.
2. Select the `Local environment template` and replace its placeholders with
   the local API key(s), budget ID(s), and category ID.
3. Start the service, then send requests from the POST category collection
   first. Run PATCH and GET as needed. To test purchase deletion, send the
   POST purchases collection first, then the delete purchases collection,
   using the same environment. The successful POST requests save `categoryId`
   and `purchaseId` to the active environment.

## Troubleshooting

- **Connection refused / could not connect:** Check that `mvn spring-boot:run`
  is still running and that `baseUrl` is `http://localhost:8080`.
- **401 Unauthorized:** Replace the template API key with a valid key from
  `src/main/resources/data/clients.json`.
- **404 budget not found:** Create a budget as described above and set
  `budgetId` to its ID from `src/main/resources/data/budgets.json`.
- **PATCH cannot find a category:** Run the POST collection successfully
  first, using the same environment, so `categoryId` is populated.
- **Repeated POST fails:** The collection uses a fixed category name. Use a
  new name or reset the local data before trying again.
