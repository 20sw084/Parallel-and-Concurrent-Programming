import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;
import java.util.function.DoubleUnaryOperator;

public class Main {

    private static final double TOLERANCE = 1e-7;
    private static final int THREADS = 4;
    private static final int MAX_DEPTH = 50;

    private static final int WARMUP_RUNS = 2;
    private static final int REPETITIONS = 7;

    static class AdaptiveIntegrationTask extends RecursiveTask<Double> {

        private final DoubleUnaryOperator f;
        private final double a;
        private final double b;
        private final double tolerance;
        private final int depth;
        private final int parallelDepth;

        AdaptiveIntegrationTask(
                DoubleUnaryOperator f,
                double a,
                double b,
                double tolerance,
                int depth,
                int parallelDepth) {

            this.f = f;
            this.a = a;
            this.b = b;
            this.tolerance = tolerance;
            this.depth = depth;
            this.parallelDepth = parallelDepth;
        }

        private double trapezoid(double x1, double x2) {
            return (x2 - x1) *
                    (f.applyAsDouble(x1) + f.applyAsDouble(x2)) / 2.0;
        }

        @Override
        protected Double compute() {

            double midpoint = (a + b) / 2.0;

            double wholeArea = trapezoid(a, b);
            double leftArea = trapezoid(a, midpoint);
            double rightArea = trapezoid(midpoint, b);

            double error = Math.abs(
                    (leftArea + rightArea) - wholeArea
            );

            // Accuracy stopping condition
            if (error < tolerance ||
                    depth >= MAX_DEPTH ||
                    midpoint == a ||
                    midpoint == b) {

                return leftArea + rightArea;
            }

            // Create tasks for both subintervals
            AdaptiveIntegrationTask leftTask =
                    new AdaptiveIntegrationTask(
                            f, a, midpoint,
                            tolerance / 2.0,
                            depth + 1,
                            parallelDepth
                    );

            AdaptiveIntegrationTask rightTask =
                    new AdaptiveIntegrationTask(
                            f, midpoint, b,
                            tolerance / 2.0,
                            depth + 1,
                            parallelDepth
                    );

            // Granularity control
            if (depth < parallelDepth) {

                // Parallel execution
                leftTask.fork();

                double rightResult = rightTask.compute();
                double leftResult = leftTask.join();

                return leftResult + rightResult;

            } else {

                // Sequential execution without creating more
                // parallel tasks
                return leftTask.compute() + rightTask.compute();
            }
        }
    }

    public static double integrate(
            DoubleUnaryOperator f,
            double a,
            double b,
            double tolerance,
            int parallelDepth,
            ForkJoinPool pool) {

        AdaptiveIntegrationTask task =
                new AdaptiveIntegrationTask(
                        f, a, b,
                        tolerance,
                        0,
                        parallelDepth
                );

        return pool.invoke(task);
    }

    public static double benchmark(
            DoubleUnaryOperator f,
            int parallelDepth,
            ForkJoinPool pool) {

        long start = System.nanoTime();

        double result = integrate(
                f, 0.0, 1.0,
                TOLERANCE,
                parallelDepth,
                pool
        );

        long end = System.nanoTime();

        return (end - start) / 1_000_000.0;
    }

    public static void main(String[] args) {

        DoubleUnaryOperator f = x -> x * (x - 1.0);

        double expected = -1.0 / 6.0;

        ForkJoinPool pool = new ForkJoinPool(THREADS);

        // Different granularity thresholds to test
        int[] thresholds = {
                0, 1, 2, 3, 4, 5, 6, 7, 8, 10, 12
        };

        double[] averageTimes = new double[thresholds.length];

        System.out.println("Adaptive Fork/Join Integration");
        System.out.println("--------------------------------");
        System.out.println("Threads: " + THREADS);
        System.out.println("Tolerance: " + TOLERANCE);
        System.out.println("Warmup runs: " + WARMUP_RUNS);
        System.out.println("Benchmark repetitions: " + REPETITIONS);
        System.out.println();

        // Warm up all configurations
        for (int threshold : thresholds) {
            for (int i = 0; i < WARMUP_RUNS; i++) {
                benchmark(f, threshold, pool);
            }
        }

        // Benchmark every threshold
        System.out.println("Threshold | Average Time (ms)");
        System.out.println("--------------------------------");

        double bestTime = Double.MAX_VALUE;
        int bestThreshold = -1;

        for (int i = 0; i < thresholds.length; i++) {

            int threshold = thresholds[i];

            double totalTime = 0.0;
            double result = 0.0;

            for (int j = 0; j < REPETITIONS; j++) {

                long start = System.nanoTime();

                result = integrate(
                        f, 0.0, 1.0,
                        TOLERANCE,
                        threshold,
                        pool
                );

                long end = System.nanoTime();

                totalTime += (end - start) / 1_000_000.0;
            }

            double averageTime = totalTime / REPETITIONS;
            averageTimes[i] = averageTime;

            // Check numerical accuracy
            if (Math.abs(result - expected) > 1e-7) {
                System.out.println(
                        "WARNING: Accuracy check failed for threshold "
                                + threshold
                );
            }

            System.out.printf(
                    "%9d | %16.4f%n",
                    threshold,
                    averageTime
            );

            if (averageTime < bestTime) {
                bestTime = averageTime;
                bestThreshold = threshold;
            }
        }

        System.out.println("--------------------------------");
        System.out.println("Best granularity threshold: "
                + bestThreshold);

        System.out.printf(
                "Best average execution time: %.4f ms%n",
                bestTime
        );

        System.out.printf(
                "Expected integral: %.12f%n",
                expected
        );

        pool.shutdown();
    }
}