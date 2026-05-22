package dev.finalto.task.Logger;

import java.io.IOException;

/**
 * This is a thread safe logger that writes entries to a single file
 * in the order they are received. It is designed to be asynchronous and minimize blocking.
 */
interface FileLogger extends AutoCloseable {


    /**
     * Adds a log entry to a BlockingQueue to be written on the file. The entry may not
     * be visible in the file until later. Once the close() method is called  the  queue and writer is drained
     * guaranteeing entries made before close() has been called appear on the file.
     *
     * @param log
     * @throws IllegalArgumentException
     */

    public void log(String log) throws IllegalArgumentException;


    /**
     * Stops accepting new entries, waits for all previously-submitted entries
     * to be written, then closes the underlying file.
     *
     * @throws IOException
     * @throws InterruptedException
     */

    public void close() throws IOException, InterruptedException;


}
