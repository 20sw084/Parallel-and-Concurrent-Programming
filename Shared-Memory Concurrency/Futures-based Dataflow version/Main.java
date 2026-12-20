
import java.util.concurrent.*;

public class Main {

    public static final int NX = 2048;
    public static final int NY = 2048;
    public static final int ITERATIONS = 50;

    // Calculate one row partition
    private static void computeRows(
            double[][] current,
            double[][] next,
            int startRow,
            int endRow) {

        for (int i = startRow; i < endRow; i++) {

            for (int j = 1; j < NY - 1; j++) {

                next[i][j] =
                        (current[i][j]
                        + current[i - 1][j]
                        + current[i + 1][j]
                        + current[i][j - 1]
                        + current[i][j + 1]) / 5.0;
            }
        }
    }

    public static void main(String[] args) {

        double[][][] matrices = {
            new double[NX][NY],
            new double[NX][NY]
        };

        // Initial heat source
        matrices[0][NX / 2][NY / 2] = 100000;

        int N = Math.min(
                Runtime.getRuntime().availableProcessors(),
                NX - 2
        );

        System.out.println("Worker threads: " + N);

        ExecutorService executor =
                Executors.newFixedThreadPool(N);

        int rowsPerThread = (NX - 2 + N - 1) / N;

        // Futures for the previous iteration
        CompletableFuture<?>[] previous = null;

        long start = System.nanoTime();

        try {

            // Schedule ALL iterations and tasks
            for (int timestep = 0;
                 timestep <= ITERATIONS;
                 timestep++) {

                // Source and destination matrices
                final double[][] current =
                        matrices[timestep % 2];

                final double[][] next =
                        matrices[(timestep + 1) % 2];

                CompletableFuture<?>[] currentTasks =
                        new CompletableFuture<?>[N];

                for (int t = 0; t < N; t++) {

                    final int threadId = t;

                    final int startRow =
                            1 + threadId * rowsPerThread;

                    final int endRow =
                            Math.min(NX - 1,
                                    startRow + rowsPerThread);

                    // Task for this partition
                    Runnable task = () ->
                            computeRows(
                                    current,
                                    next,
                                    startRow,
                                    endRow
                            );

                    if (previous == null) {

                        // First iteration has no dependencies
                        currentTasks[t] =
                                CompletableFuture.runAsync(
                                        task, executor
                                );

                    } else {

                        // Wait for ALL previous iteration tasks
                        currentTasks[t] =
                                CompletableFuture.allOf(previous)
                                        .thenRunAsync(
                                                task, executor
                                        );
                    }
                }

                // Save current iteration futures
                previous = currentTasks;
            }

            // Wait for all final iteration tasks
            CompletableFuture.allOf(previous).join();

            long end = System.nanoTime();

            // 51 updates: final matrix is matrices[1]
            double[][] result =
                    matrices[(ITERATIONS + 1) % 2];

            System.out.println(
                    "Heat value: " +
                    result[NX / 2 - 10][NY / 2 - 10]
            );

            System.out.printf("Execution time: %.3f ms%n",
                    (end - start) / 1_000_000.0);

        } finally {
            executor.shutdown();
        }
    }
}
