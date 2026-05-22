package dev.finalto.task.Logger;


import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FileLoggerTest {


    @Test
    public void singleThreadSmokeTest(@TempDir Path tempDir) throws Exception {
        Path path = tempDir.resolve("smoke_test.log");

        try (FileLogger logger = new FileLoggerImpl(path)) {
            logger.log("Log test 1: Logger should write this to the smoke.log file");
            logger.log("Log test 2: Logger should write this to the smoke.log file");


        }


        assertEquals(List.of("Log test 1: Logger should write this to the smoke.log file", "Log test 2: Logger should write this to the smoke.log file"), Files.readAllLines(path));

    }


    @Test
    public void multiThreadConcurrencyTest(@TempDir Path tempDir) throws Exception {

        Path path = tempDir.resolve("concurrent_test.log");

        int producers = 10;
        int logsPerProducer = 500;

        try (FileLogger logger = new FileLoggerImpl(path)) {
            ExecutorService pool = Executors.newFixedThreadPool(producers);

            for (int count = 0; count < producers; count++) {
                int threadId = count;

                pool.submit(() -> {
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }

                    for (int i = 0; i < logsPerProducer; i++) {
                        logger.log("Thread: " + threadId + " - " + i);
                    }
                });

            }

            // Pool shutdown
            // Assert time to shut down

            pool.shutdown();
            assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS), "Producers did not finish on time");


        }


        List<String> lines = Files.readAllLines(path);

        // Assert
        assertEquals(producers * logsPerProducer, lines.size(), "Excepted " + (producers * logsPerProducer) + " logs.");

    }
}
