import java.time.Duration;
import java.util.function.Function;

public class Demo {

    public static void benchmark(String name, Function<Runnable, Thread> threadCreator) throws InterruptedException {
        long time = System.nanoTime();
        int N = 100_000;
        Thread[] threads = new Thread[N];
        for (int i = 0; i < N; i++) {
            Runnable runnable = () -> {
                try {
                    Thread.sleep(Duration.ofSeconds(1L));
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            };
            threads[i] = threadCreator.apply(runnable);
            threads[i].start();
            // if (i % 1000 == 0) {
            // System.out.println("Created " + i + " threads");
            // }
        }
        for (Thread t : threads) {
            t.join();
        }

        long etime = System.nanoTime() - time;
        System.out.println(name + " took " + (etime / 1_000_000) + " miliseconds");
    }

    public static void main(String[] args) throws InterruptedException {
        benchmark("Threads", Thread::new);
        benchmark("Virtual Threads", Thread.ofVirtual()::unstarted);
    }
}


/*
Results: 
PS D:\\une\PPC\Parallel-and-Concurrent-Programming\Go language, Co-routines and Channels\VirtualThreadsExample>  & 'C:\Users\UmairAslam_fbt75u4\.vscode\extensions\redhat.java-1.59.0-win32-x64\jre\25.0.5.1-win32-x86_64\bin\java.exe' '-XX:+ShowCodeDetailsInExceptionMessages' '-cp' 'C:\Users\UmairAslam_fbt75u4\AppData\Roaming\Code\User\workspaceStorage\57094e6e0bfb0e45e577c2b6fe0fef91\redhat.java\jdt_ws\VirtualThreadsExample_27df3b52\bin' 'Demo' 
Threads took 40033 miliseconds
Virtual Threads took 1859 miliseconds
PS D:\\une\PPC\Parallel-and-Concurrent-Programming\Go language, Co-routines and Channels\VirtualThreadsExample> 

*/