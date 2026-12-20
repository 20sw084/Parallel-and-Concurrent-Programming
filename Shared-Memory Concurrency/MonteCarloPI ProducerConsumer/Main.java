import java.util.concurrent.*;
import java.util.concurrent.ThreadLocalRandom;

public class Main {

    private static final long TOTAL_DARTS = 10_000_000L;
    private static final int PRODUCERS = 2;

    // Special termination marker
    private static final double[] END = {-999, -999};

    // Producer: generates random 2D points
    private static void producer(
            BlockingQueue<double[]> queue,
            long darts) throws InterruptedException {

        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (long i = 0; i < darts; i++) {

            double x = random.nextDouble(-1.0, 1.0);
            double y = random.nextDouble(-1.0, 1.0);

            // Send point to consumer
            queue.put(new double[]{x, y});
        }

        // Notify consumer that this producer has finished
        queue.put(END);
    }

    // Consumer: receives points and calculates PI
    private static void consumer(
            BlockingQueue<double[]> queue,
            int producers) throws InterruptedException {

        long inside = 0;
        long total = 0;
        int finishedProducers = 0;

        while (finishedProducers < producers) {

            double[] point = queue.take();

            // Check termination signal
            if (point[0] == -999 && point[1] == -999) {
                finishedProducers++;
                continue;
            }

            double x = point[0];
            double y = point[1];

            // Check whether point is inside the circle
            if (x * x + y * y <= 1.0) {
                inside++;
            }

            total++;
        }

        // Calculate PI
        double pi = 4.0 * inside / total;

        System.out.println("Total points: " + total);
        System.out.println("Points inside circle: " + inside);
        System.out.printf("Estimated PI: %.10f%n", pi);
    }

    public static void main(String[] args)
            throws InterruptedException {

        // Bounded queue for communication
        BlockingQueue<double[]> queue =
                new ArrayBlockingQueue<>(10_000);

        // Divide workload between two producers
        long dartsPerProducer = TOTAL_DARTS / PRODUCERS;

        // Producer thread 1
        Thread producer1 = new Thread(() -> {
            try {
                producer(queue, dartsPerProducer);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // Producer thread 2
        Thread producer2 = new Thread(() -> {
            try {
                producer(queue,
                        TOTAL_DARTS - dartsPerProducer);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // Consumer thread 3
        Thread consumer = new Thread(() -> {
            try {
                consumer(queue, PRODUCERS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        long start = System.nanoTime();

        // Start all threads
        consumer.start();
        producer1.start();
        producer2.start();

        // Wait for completion
        producer1.join();
        producer2.join();
        consumer.join();

        long end = System.nanoTime();

        System.out.printf("Execution time: %.3f ms%n",
                (end - start) / 1_000_000.0);
    }
}