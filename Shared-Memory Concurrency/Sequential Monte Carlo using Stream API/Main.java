import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.LongStream;

public class Main {

    private static final long TOTAL_DARTS = 10_000_000L;
    private static final int REPETITIONS = 10;

    // Sequential Monte Carlo using Stream API
    private static long sequential(long totalDarts) {

        return LongStream.range(0, totalDarts)
                .filter(i -> {
                    ThreadLocalRandom random =
                            ThreadLocalRandom.current();

                    double x = random.nextDouble(-1.0, 1.0);
                    double y = random.nextDouble(-1.0, 1.0);

                    return x * x + y * y <= 1.0;
                })
                .count();
    }

    // Parallel Monte Carlo using Parallel Stream API
    private static long parallel(long totalDarts) {

        return LongStream.range(0, totalDarts)
                .parallel()
                .filter(i -> {
                    ThreadLocalRandom random =
                            ThreadLocalRandom.current();

                    double x = random.nextDouble(-1.0, 1.0);
                    double y = random.nextDouble(-1.0, 1.0);

                    return x * x + y * y <= 1.0;
                })
                .count();
    }

    // Calculate PI
    private static double estimatePi(long inside, long total) {
        return 4.0 * inside / total;
    }

    public static void main(String[] args) {

        System.out.println("Monte Carlo Estimation of PI");
        System.out.println("Total darts: " + TOTAL_DARTS);
        System.out.println();

        // Warm-up
        sequential(TOTAL_DARTS / 10);
        parallel(TOTAL_DARTS / 10);

        // Sequential benchmark
        long sequentialTotal = 0;
        long sequentialInside = 0;

        for (int r = 0; r < REPETITIONS; r++) {

            long start = System.nanoTime();

            long inside = sequential(TOTAL_DARTS);

            long end = System.nanoTime();

            sequentialTotal += end - start;
            sequentialInside = inside;
        }

        double sequentialMs =
                sequentialTotal / (double) REPETITIONS / 1_000_000.0;

        System.out.printf("Sequential PI: %.10f%n",
                estimatePi(sequentialInside, TOTAL_DARTS));

        System.out.printf("Sequential average: %.3f ms%n%n",
                sequentialMs);

        // Parallel benchmark
        long parallelTotal = 0;
        long parallelInside = 0;

        for (int r = 0; r < REPETITIONS; r++) {

            long start = System.nanoTime();

            long inside = parallel(TOTAL_DARTS);

            long end = System.nanoTime();

            parallelTotal += end - start;
            parallelInside = inside;
        }

        double parallelMs =
                parallelTotal / (double) REPETITIONS / 1_000_000.0;

        double speedup = sequentialMs / parallelMs;

        System.out.printf("Parallel PI: %.10f%n",
                estimatePi(parallelInside, TOTAL_DARTS));

        System.out.printf("Parallel average: %.3f ms%n",
                parallelMs);

        System.out.printf("Speedup: %.2fx%n", speedup);
    }
}
