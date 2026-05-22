package dev.finalto.task.Logger;


import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.*;


/**
 * This is the {@link FileLogger} Implementation and serves as the interface's  orchestrator
 * <p>
 * <p>
 * This is achieved using Producer-Consumer pattern whereby the client maybe multiple threads of producers
 * and the {@link FileLoggerImpl} acts the consumer using internal writer and {@link FileWriterTask} which is run.
 * using the {@link ExecutorService}.
 */

public class FileLoggerImpl implements FileLogger {

    private final BlockingQueue<String> dataQueue;
    private final BufferedWriter writer;
    private final ExecutorService executor;

    // This acts a direct reference to the poison pill which will guarantee that the stop calls are intended.
    private static final String POISON = new String("STOP");
    private volatile boolean running = false;


    public FileLoggerImpl(Path path) throws IOException {


        this.dataQueue = new LinkedBlockingQueue<>();

        this.writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);

        this.running = true;

        this.executor = Executors.newSingleThreadExecutor(r -> new Thread(r, "FileLogger-Consumer"));
        this.executor.execute(new FileWriterTask(dataQueue, writer, POISON));


    }


    @Override
    public void log(String log) throws IllegalStateException {
        if (!running) {
            throw new IllegalStateException("Logger is closed , please make up a new instance");
        }
        dataQueue.add(log);

    }


    @Override
    public void close() throws IOException, InterruptedException {

        // Rejects new log() calls.
        running = false;

        // Signals end of stream to the fileWriterTask . The intention is that logs already queued should be drained before
        // the poison pill.
        dataQueue.put(POISON);

        // Stop accepting new tasks. waits for 5 seconds for the fileWriterTask to drain.
        executor.shutdown();

        if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }

        writer.close();
    }
}
