import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;
import java.util.function.DoubleUnaryOperator;

public class Main {

    private static final double TOLERANCE = 1e-7;
    private static final int THREADS = 4;
    private static final int MAX_DEPTH = 50;

    // Recursive Fork/Join task
    static class AdaptiveIntegrationTask extends RecursiveTask<Double> {

        private final DoubleUnaryOperator f;
        private final double a;
        private final double b;
        private final double tolerance;
        private final int depth;

        AdaptiveIntegrationTask(
                DoubleUnaryOperator f,
                double a,
                double b,
                double tolerance,
                int depth) {

            this.f = f;
            this.a = a;
            this.b = b;
            this.tolerance = tolerance;
            this.depth = depth;
        }

        // Calculate trapezoidal area over [a, b]
        private double trapezoid(double a, double b) {
            return (b - a) * (f.applyAsDouble(a)
                    + f.applyAsDouble(b)) / 2.0;
        }

        @Override
        protected Double compute() {

            double midpoint = (a + b) / 2.0;

            // Area of the complete interval
            double wholeArea = trapezoid(a, b);

            // Areas of the two half intervals
            double leftArea = trapezoid(a, midpoint);
            double rightArea = trapezoid(midpoint, b);

            // Compare the two approximations
            double error = Math.abs(
                    (leftArea + rightArea) - wholeArea
            );

            // Stop if the required accuracy is achieved
            if (error < tolerance ||
                    depth >= MAX_DEPTH ||
                    midpoint == a ||
                    midpoint == b) {

                return leftArea + rightArea;
            }

            // Further subdivision is required
            AdaptiveIntegrationTask leftTask =
                    new AdaptiveIntegrationTask(
                            f, a, midpoint,
                            tolerance / 2.0, depth + 1
                    );

            AdaptiveIntegrationTask rightTask =
                    new AdaptiveIntegrationTask(
                            f, midpoint, b,
                            tolerance / 2.0, depth + 1
                    );

            // Fork left task and compute right task
            leftTask.fork();

            double rightResult = rightTask.compute();
            double leftResult = leftTask.join();

            return leftResult + rightResult;
        }
    }

    public static double integrate(
            DoubleUnaryOperator f,
            double a,
            double b,
            double tolerance,
            ForkJoinPool pool) {

        AdaptiveIntegrationTask task =
                new AdaptiveIntegrationTask(
                        f, a, b, tolerance, 0
                );

        return pool.invoke(task);
    }

    public static void main(String[] args) {

        // Function: f(x) = x * (x - 1)
        DoubleUnaryOperator f = x -> x * (x - 1.0);

        double a = 0.0;
        double b = 1.0;

        ForkJoinPool pool = new ForkJoinPool(THREADS);

        long start = System.nanoTime();

        double result = integrate(
                f, a, b, TOLERANCE, pool
        );

        long end = System.nanoTime();

        double timeMs = (end - start) / 1_000_000.0;

        System.out.println("Adaptive Fork/Join Integration");
        System.out.println("--------------------------------");
        System.out.println("Function: f(x) = x * (x - 1)");
        System.out.println("Interval: [" + a + ", " + b + "]");
        System.out.println("Tolerance: " + TOLERANCE);
        System.out.println("Threads: " + THREADS);

        System.out.printf("Integral result: %.12f%n", result);
        System.out.printf("Execution time: %.3f ms%n", timeMs);

        // Exact integral = -1/6
        double expected = -1.0 / 6.0;

        System.out.printf("Exact result: %.12f%n", expected);
        System.out.printf("Absolute error: %.12e%n",
                Math.abs(result - expected));

        pool.shutdown();
    }
}
