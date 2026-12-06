package com.collective404.budget.store;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Provides synchronized access to the budget service's JSON data files.
 */
@Component
public final class BudgetDataStore {

    /** Logger for data-store diagnostics. */
    private static final Logger LOGGER =
            LoggerFactory.getLogger(BudgetDataStore.class);

    /** JSON mapper used for datastore files. */
    private final ObjectMapper objectMapper;
    /** Directory containing the JSON datastore files. */
    private final Path dataDirectory;
    /** Lock shared by all operations on this store. */
    private final Object lock = new Object();

    /**
     * Creates a store using the configured data directory.
     *
     * <p>The directory comes from the {@code budget.data-dir} property
     * (set by the {@code BUDGET_DATA_DIR} environment variable in the
     * cloud deployment). Locally it falls back to the repository's
     * {@code src/main/resources/data} folder.</p>
     *
     * @param objectMapper the JSON mapper
     * @param dataDirectory the directory containing the data files
     */
    @Autowired
    public BudgetDataStore(
            final ObjectMapper objectMapper,
            @Value("${budget.data-dir:src/main/resources/data}")
            final String dataDirectory
    ) {
        this(objectMapper, Paths.get(dataDirectory));
    }

    /**
     * Creates a store using the specified data directory.
     *
     * @param objectMapper the JSON mapper
     * @param dataDirectory the directory containing the data files
     */
    public BudgetDataStore(
            final ObjectMapper objectMapper,
            final Path dataDirectory
    ) {
        this.objectMapper = objectMapper;
        this.dataDirectory = dataDirectory.toAbsolutePath().normalize();
        LOGGER.info("Budget data directory resolved to {}", this.dataDirectory);
    }

    /**
     * Runs a multi-step data operation while preventing other store operations
     * from reading or writing the files.
     *
     * @param <T> the operation result type
     * @param operation the operation to run
     * @return the operation result
     * @throws IOException if a file operation fails
     */
    public <T> T withExclusiveLock(
            final DataStoreOperation<T> operation
    ) throws IOException {
        synchronized (lock) {
            return operation.execute();
        }
    }

    /**
     * Reads a list from a JSON file.
     *
     * @param <T> the element type
     * @param fileName the file name
     * @param typeRef the type reference
     * @return the list
     * @throws IOException if an I/O error occurs
     */
    public <T> List<T> readList(
            final String fileName,
            final TypeReference<List<T>> typeRef
    ) throws IOException {
        synchronized (lock) {
            final Path filePath = getDataFilePath(fileName);
            final List<T> records;
            if (Files.size(filePath) == 0) {
                records = new ArrayList<>();
            } else {
                records = objectMapper.readValue(filePath.toFile(), typeRef);
            }
            if ("budgets.json".equals(fileName) && LOGGER.isInfoEnabled()) {
                LOGGER.info("Read {} budget records from {}",
                        records.size(), filePath);
            }
            return records;
        }
    }

    /**
     * Writes a list to a JSON file.
     *
     * @param <T> the element type
     * @param fileName the file name
     * @param list the list to write
     * @throws IOException if an I/O error occurs
     */
    public <T> void writeList(
            final String fileName,
            final List<T> list
    ) throws IOException {
        synchronized (lock) {
            final Path filePath = getDataFilePath(fileName);
            Files.createDirectories(filePath.getParent());
            objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(filePath.toFile(), list);
        }
    }

    private Path getDataFilePath(final String fileName) {
        final Path filePath = dataDirectory.resolve(fileName).normalize();
        if (!filePath.startsWith(dataDirectory)) {
            throw new IllegalArgumentException(
                    "Data file must be inside the data directory");
        }
        return filePath;
    }

    @FunctionalInterface
    public interface DataStoreOperation<T> {
        /**
         * Executes the data operation.
         *
         * @return the operation result
         * @throws IOException if a file operation fails
         */
        T execute() throws IOException;
    }
}
