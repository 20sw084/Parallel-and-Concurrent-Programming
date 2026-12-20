import java.util.concurrent.TimeUnit;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.LongStream;

public class Main {

    private static final long N = 10_000_000L;
    private static final int REPETITIONS = 3;

    // Calculate one trapezoid's area
    private static double trapezoid(
            DoubleUnaryOperator f,
            double a,
            double h,
            long i) {

        double x0 = a + i * h;
        double x1 = a + (i + 1) * h;

        return (f.applyAsDouble(x0)
                + f.applyAsDouble(x1)) * h / 2.0;
    }

    // Sequential Stream implementation
    public static double integrateSequential(
            DoubleUnaryOperator f,
            double a,
            double b,
            long n) {

        double h = (b - a) / n;

        return LongStream.range(0, n)
                .mapToDouble(i -> trapezoid(f, a, h, i))
                .sum();
    }

    // Parallel Stream implementation
    public static double integrateParallel(
            DoubleUnaryOperator f,
            double a,
            double b,
            long n) {

        double h = (b - a) / n;

        return LongStream.range(0, n)
                .parallel()
                .mapToDouble(i -> trapezoid(f, a, h, i))
                .sum();
    }

    // Measure average execution time
    public static double benchmark(
            java.util.function.DoubleSupplier operation) {

        long totalTime = 0;

        for (int i = 0; i < REPETITIONS; i++) {

            long start = System.nanoTime();

            double result = operation.getAsDouble();

            long end = System.nanoTime();

            totalTime += (end - start);

        }

        return totalTime / (double) REPETITIONS
                / 1_000_000.0;
    }

    public static void main(String[] args) {

        DoubleUnaryOperator f = x -> x * (x - 1.0);

        double a = 0.0;
        double b = 1.0;

        // Warm-up both implementations
        integrateSequential(f, a, b, N);
        integrateParallel(f, a, b, N);

        // Benchmark sequential version
        double sequentialTime = benchmark(
                () -> integrateSequential(f, a, b, N)
        );

        // Benchmark parallel version
        double parallelTime = benchmark(
                () -> integrateParallel(f, a, b, N)
        );

        // Calculate results
        double sequentialResult =
                integrateSequential(f, a, b, N);

        double parallelResult =
                integrateParallel(f, a, b, N);

        double exactResult = -1.0 / 6.0;

        double speedup = sequentialTime / parallelTime;

        System.out.println("Trapezoidal Integration using Streams");
        System.out.println("--------------------------------------");

        System.out.println("Number of trapezoids: " + N);
        System.out.println("Repetitions: " + REPETITIONS);

        System.out.println("\nSequential Stream:");
        System.out.printf("Result: %.12f%n", sequentialResult);
        System.out.printf("Average time: %.3f ms%n",
                sequentialTime);

        System.out.println("\nParallel Stream:");
        System.out.printf("Result: %.12f%n", parallelResult);
        System.out.printf("Average time: %.3f ms%n",
                parallelTime);

        System.out.println("\nComparison:");
        System.out.printf("Speedup: %.2fx%n", speedup);

        System.out.printf("Exact result: %.12f%n", exactResult);

        System.out.printf(
                "Sequential absolute error: %.12e%n",
                Math.abs(sequentialResult - exactResult)
        );

        System.out.printf(
                "Parallel absolute error: %.12e%n",
                Math.abs(parallelResult - exactResult)
        );
    }
}