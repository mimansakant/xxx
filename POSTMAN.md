# Running the Postman collections

These collections exercise the Budget Service running locally at
`http://localhost:8080`. They are in the `postman` directory:

- `post-category.postman_collection.json`
- `patch-category.postman_collection.json`
- `get-budget.postman_collection.json`
- `local.postman_environment.json` (a template with placeholder values)

The file `budget-api.postman_collection.json` is currently empty. Import and
run the three endpoint-specific collections above instead.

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

The POST collection creates a category named `Postman category` and stores its
ID in the `categoryId` environment variable. Run it before the PATCH collection.
If you run the POST collection again, its fixed category name may already
exist; use a fresh local data set or change the request's category name.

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

Run the POST collection first. The example uses the environment template;
replace the placeholder values (or use your own untracked local environment
file). The command exports the `categoryId` set by the successful POST request:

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
collection, replacing the placeholder values. It exports the generated
`categoryId` for the PATCH and GET runs:

```cmd
newman run postman\post-category.postman_collection.json --environment postman\local.postman_environment.json --env-var "apiKey=YOUR_CLIENT_API_KEY" --env-var "budgetId=YOUR_CLIENT_BUDGET_UUID" --env-var "otherClientBudgetId=OTHER_CLIENT_BUDGET_UUID" --export-environment postman\local-run.postman_environment.json
```

Then run PATCH and GET:

```cmd
newman run postman\patch-category.postman_collection.json --environment postman\local-run.postman_environment.json

newman run postman\get-budget.postman_collection.json --environment postman\local-run.postman_environment.json --env-var "otherApiKey=OTHER_CLIENT_API_KEY"
```

## Run with Postman Desktop

1. Import the three endpoint-specific collection JSON files and
   `local.postman_environment.json`.
2. Select the `Local` environment and replace its placeholder values with the
   local API key(s) and budget ID(s).
3. Start the service, then select and send requests from the POST collection
   first, PATCH second, and GET third. The successful POST request saves
   `categoryId` to the active environment.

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
