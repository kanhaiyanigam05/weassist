package egss.chatapp.services;

import javafx.application.Platform;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class AsyncService {
    private static final ExecutorService networkExecutor = Executors.newFixedThreadPool(5,
            r -> new Thread(r, "Network-Thread"));
    private static final ExecutorService dbExecutor = Executors.newFixedThreadPool(3,
            r -> new Thread(r, "DB-Thread"));
    private static final ScheduledExecutorService scheduledExecutor =
            Executors.newScheduledThreadPool(2, r -> new Thread(r, "Scheduled-Thread"));

    // Database operations
    public static <T> CompletableFuture<T> runDatabaseAsync(Supplier<T> databaseOperation) {
        return CompletableFuture.supplyAsync(databaseOperation, dbExecutor);
    }

    public static CompletableFuture<Void> runDatabaseAsync(Runnable databaseOperation) {
        return CompletableFuture.runAsync(databaseOperation, dbExecutor);
    }

    // Network operations
    public static <T> CompletableFuture<T> runNetworkAsync(Supplier<T> networkOperation) {
        return CompletableFuture.supplyAsync(networkOperation, networkExecutor);
    }

    public static CompletableFuture<Void> runNetworkAsync(Runnable networkOperation) {
        return CompletableFuture.runAsync(networkOperation, networkExecutor);
    }

    // General background operations
    public static <T> CompletableFuture<T> runAsync(Supplier<T> supplier) {
        return CompletableFuture.supplyAsync(supplier, dbExecutor);
    }

    public static CompletableFuture<Void> runAsync(Runnable runnable) {
        return CompletableFuture.runAsync(runnable, dbExecutor);
    }

    // UI thread safe operations
    public static void runOnFxThread(Runnable uiOperation) {
        if (Platform.isFxApplicationThread()) {
            uiOperation.run();
        } else {
            Platform.runLater(uiOperation);
        }
    }

    // Database operation with UI update
    public static <T> void fetchDataWithUIUpdate(
            Supplier<T> dataFetcher,
            Consumer<T> uiUpdater,
            Consumer<Exception> errorHandler) {

        runDatabaseAsync(dataFetcher)
                .thenAccept(data -> runOnFxThread(() -> uiUpdater.accept(data)))
                .exceptionally(throwable -> {
                    runOnFxThread(() -> errorHandler.accept((Exception) throwable.getCause()));
                    return null;
                });
    }

    // Network operation with UI update
    public static <T> void fetchNetworkDataWithUIUpdate(
            Supplier<T> networkFetcher,
            Consumer<T> uiUpdater,
            Consumer<Exception> errorHandler) {

        runNetworkAsync(networkFetcher)
                .thenAccept(data -> runOnFxThread(() -> uiUpdater.accept(data)))
                .exceptionally(throwable -> {
                    runOnFxThread(() -> errorHandler.accept((Exception) throwable.getCause()));
                    return null;
                });
    }

    // Scheduled operations
    public static ScheduledFuture<?> scheduleRepeating(Runnable task,
                                                       long initialDelay,
                                                       long period,
                                                       TimeUnit unit) {
        return scheduledExecutor.scheduleAtFixedRate(task, initialDelay, period, unit);
    }

    public static ScheduledFuture<?> scheduleOnce(Runnable task, long delay, TimeUnit unit) {
        return scheduledExecutor.schedule(task, delay, unit);
    }

    public static void shutdown() {
        try {
            networkExecutor.shutdown();
            dbExecutor.shutdown();
            scheduledExecutor.shutdown();

            if (!networkExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                networkExecutor.shutdownNow();
            }
            if (!dbExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                dbExecutor.shutdownNow();
            }
            if (!scheduledExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduledExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            networkExecutor.shutdownNow();
            dbExecutor.shutdownNow();
            scheduledExecutor.shutdownNow();
        }
    }
}