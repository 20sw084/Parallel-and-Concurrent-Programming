import java.util.concurrent.*;

public class Main {

    public static final int NX = 2048;
    public static final int NY = 2048;
    public static final int ITERATIONS = 50;

    public static void main(String[] args) throws Exception {

        double[][] oldm = new double[NX][NY];
        double[][] newm = new double[NX][NY];

        // Initial heat source
        oldm[NX / 2][NY / 2] = 100000;

        // Number of worker threads cannot exceed processors
        int N = Math.min(
                Runtime.getRuntime().availableProcessors(),
                NX - 2
        );

        System.out.println("Worker threads: " + N);

        ExecutorService executor =
                Executors.newFixedThreadPool(N);

        // All workers must arrive before advancing
        Phaser phaser = new Phaser(N);

        int rowsPerThread = (NX - 2 + N - 1) / N;

        long start = System.nanoTime();

        try {

            Future<?>[] futures = new Future<?>[N];

            for (int t = 0; t < N; t++) {

                final int threadId = t;

                futures[t] = executor.submit(() -> {

                    // Each thread has its own matrix references
                    double[][] current = oldm;
                    double[][] next = newm;

                    // Assign rows to this thread
                    int startRow =
                            1 + threadId * rowsPerThread;

                    int endRow =
                            Math.min(NX - 1,
                                    startRow + rowsPerThread);

                    // Perform all iterations
                    for (int timestep = 0;
                         timestep <= ITERATIONS;
                         timestep++) {

                        // Calculate assigned rows
                        for (int i = startRow;
                             i < endRow; i++) {

                            for (int j = 1; j < NY - 1; j++) {

                                next[i][j] =
                                        (current[i][j]
                                        + current[i - 1][j]
                                        + current[i + 1][j]
                                        + current[i][j - 1]
                                        + current[i][j + 1]) / 5.0;
                            }
                        }

                        // Wait until ALL threads finish this iteration
                        phaser.arriveAndAwaitAdvance();

                        // Swap matrices
                        double[][] tmp = current;
                        current = next;
                        next = tmp;
                    }
                });
            }

            // Wait for all workers
            for (Future<?> future : futures) {
                future.get();
            }

            long end = System.nanoTime();

            // 51 updates, matching the original <= loop
            System.out.println(
                    "Heat value: " +
                    oldm[NX / 2 - 10][NY / 2 - 10]
            );

            System.out.printf("Execution time: %.3f ms%n",
                    (end - start) / 1_000_000.0);

        } finally {
            executor.shutdown();
        }
    }
}
