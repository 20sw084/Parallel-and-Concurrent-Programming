import java.util.concurrent.*;
import java.util.function.DoubleUnaryOperator;

public class Main {

    static final int THREADS = 4;

    // Fork/Join task
    static class IntegrationTask extends RecursiveTask<Double> {

        private final DoubleUnaryOperator f;
        private final double a;
        private final double h;
        private final long start;
        private final long end;
        private final long threshold;

        IntegrationTask(
                DoubleUnaryOperator f,
                double a,
                double h,
                long start,
                long end,
                long threshold) {

            this.f = f;
            this.a = a;
            this.h = h;
            this.start = start;
            this.end = end;
            this.threshold = threshold;
        }

        @Override
        protected Double compute() {

            long size = end - start;

            // Base case: calculate directly
            if (size <= threshold) {

                double sum = 0.0;

                for (long i = start; i < end; i++) {

                    double x0 = a + i * h;
                    double x1 = a + (i + 1) * h;

                    sum += (f.applyAsDouble(x0)
                          + f.applyAsDouble(x1)) / 2.0;
                }

                return sum * h;
            }

            // Divide task into two smaller tasks
            long middle = start + size / 2;

            IntegrationTask left =
                    new IntegrationTask(
                            f, a, h,
                            start, middle, threshold
                    );

            IntegrationTask right =
                    new IntegrationTask(
                            f, a, h,
                            middle, end, threshold
                    );

            // Execute left task asynchronously
            left.fork();

            // Execute right task in current worker
            double rightResult = right.compute();

            // Wait for left task
            double leftResult = left.join();

            // Combine partial results
            return leftResult + rightResult;
        }
    }

    // Fork/Join integration
    static double integrateForkJoin(
            DoubleUnaryOperator f,
            double a,
            double b,
            double resolution,
            ForkJoinPool pool,
            long threshold) {

        if (resolution <= 0 || b <= a || threshold <= 0) {
            throw new IllegalArgumentException(
                    "Invalid integration parameters"
            );
        }

        long n = (long) Math.ceil((b - a) / resolution);
        double h = (b - a) / n;

        IntegrationTask task =
                new IntegrationTask(
                        f, a, h, 0, n, threshold
                );

        return pool.invoke(task);
    }

    // Sequential benchmark
    static double integrateSequential(
            DoubleUnaryOperator f,
            double a,
            double b,
            double resolution) {

        long n = (long) Math.ceil((b - a) / resolution);
        double h = (b - a) / n;

        double sum = 0.0;

        for (long i = 0; i < n; i++) {

            double x0 = a + i * h;
            double x1 = a + (i + 1) * h;

            sum += (f.applyAsDouble(x0)
                  + f.applyAsDouble(x1)) / 2.0;
        }

        return sum * h;
    }

    // Benchmark Fork/Join
    static double benchmarkForkJoin(
            DoubleUnaryOperator f,
            double a,
            double b,
            double resolution,
            ForkJoinPool pool,
            long threshold,
            int repetitions) {

        long totalNanos = 0;
        double result = 0.0;

        for (int i = 0; i < repetitions; i++) {

            long start = System.nanoTime();

            result = integrateForkJoin(
                    f, a, b, resolution, pool, threshold
            );

            totalNanos += System.nanoTime() - start;
        }

        if (Double.isNaN(result)) {
            throw new ArithmeticException("Invalid result");
        }

        return totalNanos / (double) repetitions / 1_000_000.0;
    }

    public static void main(String[] args) {

        // Function: f(x) = x * (x - 1)
        DoubleUnaryOperator f = x -> x * (x - 1.0);

        double a = 0.0;
        double b = 1.0;
        double resolution = 1e-7;

        int repetitions = 3;

        // Different granularity thresholds
        long[] thresholds = {
                1_000,
                5_000,
                10_000,
                25_000,
                50_000,
                100_000,
                250_000,
                500_000,
                1_000_000
        };

        long intervals =
                (long) Math.ceil((b - a) / resolution);

        System.out.println("Trapezoidal Integration - Fork/Join");
        System.out.println("------------------------------------");
        System.out.println("Function: f(x) = x * (x - 1)");
        System.out.println("Interval: [" + a + ", " + b + "]");
        System.out.println("Resolution: " + resolution);
        System.out.println("Subintervals: " + intervals);
        System.out.println("Worker threads: " + THREADS);

        // Sequential reference
        long start = System.nanoTime();

        double reference = integrateSequential(
                f, a, b, resolution
        );

        double sequentialMs =
                (System.nanoTime() - start) / 1_000_000.0;

        System.out.printf(
                "%nSequential result: %.12f%n", reference
        );

        System.out.printf(
                "Sequential time: %.3f ms%n", sequentialMs
        );

        ForkJoinPool pool = new ForkJoinPool(THREADS);

        try {

            // Warm-up
            integrateForkJoin(
                    f, a, b, resolution, pool, 100_000
            );

            System.out.printf(
                    "%n%-12s | %-12s | %-10s | %-14s%n",
                    "Threshold",
                    "Parallel ms",
                    "Speedup",
                    "Result"
            );

            double bestTime = Double.MAX_VALUE;
            long bestThreshold = -1;

            for (long threshold : thresholds) {

                double result = integrateForkJoin(
                        f, a, b, resolution, pool, threshold
                );

                if (Math.abs(result - reference) > 1e-9) {
                    throw new IllegalStateException(
                            "Incorrect result for threshold "
                                    + threshold
                    );
                }

                double parallelMs = benchmarkForkJoin(
                        f, a, b, resolution,
                        pool, threshold, repetitions
                );

                double speedup = sequentialMs / parallelMs;

                System.out.printf(
                        "%-12d | %12.3f | %8.2fx | %.10f%n",
                        threshold,
                        parallelMs,
                        speedup,
                        result
                );

                if (parallelMs < bestTime) {
                    bestTime = parallelMs;
                    bestThreshold = threshold;
                }
            }

            System.out.println();
            System.out.println(
                    "Best threshold: " + bestThreshold
            );

            System.out.printf(
                    "Best Fork/Join time: %.3f ms%n",
                    bestTime
            );

        } finally {
            pool.shutdown();
        }
    }
}
